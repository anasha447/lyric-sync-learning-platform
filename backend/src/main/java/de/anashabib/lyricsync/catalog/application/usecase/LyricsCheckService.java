package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LyricsCheck;
import de.anashabib.lyricsync.catalog.application.port.out.LyricsCheckRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.ProofreadingPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.ProofreadingException;
import de.anashabib.lyricsync.catalog.domain.model.AnalysisRun;
import de.anashabib.lyricsync.catalog.domain.model.LyricsMark;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.model.enums.LyricsCheckState;
import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
class LyricsCheckService implements CheckLyricsUseCase {

    private final SongRepositoryPort songs;
    private final LyricsCheckRepositoryPort checks;
    private final ProofreadingPort ai;
    private final TransactionOperations transaction;
    private final ApplicationEventPublisher events;

    boolean isSetUp() {
        return ai.isSetUp();
    }

    /** Call it in the transaction that saves the song. The AI is asked after that. */
    void startFor(Song song) {
        UUID check = UUID.randomUUID();
        if (!checks.start(song.id(), check, Instant.now())) {
            throw new IllegalStateException("The lyrics are being checked");
        }
        events.publishEvent(new LyricsCheckRequested(song.id(), check));
    }

    @Async
    @TransactionalEventListener
    void check(LyricsCheckRequested request) {
        if (!checks.take(request.checkId())) {
            return;
        }
        List<String> lines = songs.findById(request.songId()).stream().flatMap(song -> song.lines().stream())
                .filter(line -> !line.instrumental()).map(SongLine::rawText).distinct().toList();
        try {
            List<LyricsMark> found = lines.isEmpty() ? List.of() : ai.read(lines); // no transaction while waiting
            transaction.executeWithoutResult(status -> store(request, found));
        } catch (ProofreadingException e) {
            log.warn("The lyrics of song {} weren't checked: {}", request.songId(), e.getMessage());
            checks.finish(request.checkId(), LyricsCheckState.UNAVAILABLE);
        }
    }

    private void store(LyricsCheckRequested request, List<LyricsMark> found) {
        if (!checks.finish(request.checkId(), LyricsCheckState.DONE)) {
            return;
        }
        checks.replaceOpenMarks(request.songId(), found);
        songs.findById(request.songId()).ifPresent(song -> {
            long open = marksOf(song).stream().filter(mark -> mark.decision() == null).count();
            log.info("The AI marked {} places in the lyrics of song {}", open, song.slug().value());
            if (song.status() == SongStatus.DRAFT && open == 0) {
                Song next = songs.save(corrected(song.submitForAnalysis(AnalysisRun.startingAt(Instant.now()))));
                events.publishEvent(AnalysisRequest.of(next));
            }
        });
    }

    /** @param processing a song that is about to be analysed; the accepted corrections go into its lyrics */
    Song corrected(Song processing) {
        Map<String, List<LyricsMark>> accepted = marksOf(processing).stream()
                .filter(mark -> mark.decision() == MarkDecision.ACCEPTED).collect(Collectors.groupingBy(LyricsMark::line));
        if (accepted.isEmpty()) {
            return processing;
        }
        checks.removeAccepted(processing.id());
        return processing.withLyrics(processing.lines().stream()
                .map(line -> new SongLine(null, line.lineIndex(),
                        LyricsMark.correct(line.rawText(), accepted.getOrDefault(line.rawText(), List.of())),
                        line.startMs(), line.endMs(), line.instrumental(), null, null))
                .toList());
    }

    boolean hasWaitingCorrections(Song song) {
        return marksOf(song).stream().anyMatch(mark -> mark.decision() == MarkDecision.ACCEPTED);
    }

    @Override
    public Optional<LyricsCheck> check(UUID songId) {
        return songs.findById(songId).map(this::checkOf);
    }

    @Override
    public Optional<LyricsCheck> start(UUID songId) {
        if (!ai.isSetUp()) {
            throw new IllegalStateException("The AI isn't set up: CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_AI_TOKEN are missing");
        }
        return transaction.execute(status -> songs.findById(songId).map(song -> {
            requireChangeable(song);
            startFor(song);
            return checkOf(song);
        }));
    }

    @Override
    public Optional<LyricsCheck> accept(UUID markId, String correction, boolean wholeLine) {
        return decide(markId, MarkDecision.ACCEPTED, correction.strip(), wholeLine);
    }

    @Override
    public Optional<LyricsCheck> ignore(UUID markId) {
        return decide(markId, MarkDecision.IGNORED, null, false);
    }

    @Override
    public Optional<LyricsCheck> reopen(UUID markId) {
        return decide(markId, null, null, false);
    }

    private Optional<LyricsCheck> decide(UUID markId, MarkDecision decision, String correction, boolean wholeLine) {
        return transaction.execute(status -> checks.songOf(markId).flatMap(songs::findById).map(song -> {
            requireChangeable(song);
            checks.decide(markId, decision, correction, wholeLine);
            return checkOf(song);
        }));
    }

    @Override
    public void giveUpOnChecksStartedBefore(Instant limit) {
        checks.giveUpStartedBefore(limit);
    }

    private static void requireChangeable(Song song) {
        if (song.status() == SongStatus.PROCESSING || song.status() == SongStatus.PUBLISHED) {
            throw new IllegalStateException("The lyrics can't be changed while the song is " + song.status());
        }
    }

    private LyricsCheck checkOf(Song song) {
        List<LyricsMark> marks = marksOf(song);
        return new LyricsCheck(song.id(), checks.stateOf(song.id()).orElse(null),
                (int) marks.stream().filter(mark -> mark.decision() == null).count(),
                marks.stream().map(mark -> new LyricsCheck.Mark(mark.id(), mark.line(), song.lines().stream()
                        .filter(line -> line.rawText().equals(mark.line()))
                        .map(line -> new LyricsCheck.Line(line.lineIndex(), line.startMs(), line.endMs())).toList(),
                        mark.start(), mark.end(), mark.wrong(), mark.suggestions(), mark.reason(), mark.decision(),
                        mark.correction(), mark.wholeLine()))
                        .sorted((a, b) -> a.lines().getFirst().index() != b.lines().getFirst().index()
                                ? Integer.compare(a.lines().getFirst().index(), b.lines().getFirst().index())
                                : Integer.compare(a.start(), b.start()))
                        .toList());
    }

    /** Without those about a text that isn't in the lyrics any more. */
    private List<LyricsMark> marksOf(Song song) {
        Set<String> texts = song.lines().stream().map(SongLine::rawText).collect(Collectors.toSet());
        return checks.marksOf(song.id()).stream().filter(mark -> texts.contains(mark.line())).toList();
    }
}
