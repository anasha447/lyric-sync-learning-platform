package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SongAnalysisService implements RecordAnalysisUseCase {

    private final SongRepositoryPort songs;
    private final TokenRepositoryPort tokens;
    private final CaseRepositoryPort cases;
    private final DictionaryPort dictionary;
    private final LineTranslator translator;
    private final CaseReviewer reviewer;
    private final TransactionOperations transaction;

    @Override
    public void succeeded(SongAnalysis analysis) {
        // The translations come first and are saved on their own: no waiting for another service while holding
        // database locks, and when storing the tokens fails and is tried again, no line is paid for twice.
        waitingFor(analysis.runId(), analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            translator.translate(song);
            SongAnalysis reviewed = reviewer.review(song, analysis);
            transaction.executeWithoutResult(status -> store(reviewed));
        });
    }

    private void store(SongAnalysis analysis) {
        waitingFor(analysis.runId(), analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            SongAnalysis linked = dictionary.link(analysis);
            tokens.replace(song, linked);
            cases.replace(song, linked);
            songs.save(song.analysisSucceeded());
            log.info("Song {} analysed", song.slug().value());
        });
    }

    @Override
    @Transactional
    public void failed(UUID songId, UUID runId, String reason) {
        waitingFor(runId, songId).ifPresent(song -> {
            songs.save(song.analysisFailed(reason));
            log.warn("Analysing song {} failed: {}", song.slug().value(), reason);
        });
    }

    @Override
    public void giveUpOnAnalysesStartedBefore(Instant limit) {
        for (UUID id : songs.findAnalysisStartedBefore(limit)) {
            try {
                transaction.executeWithoutResult(status -> giveUp(id, limit));
            } catch (OptimisticLockingFailureException e) {
                log.info("Song {} got its answer at the last moment", id);
            }
        }
    }

    private void giveUp(UUID id, Instant limit) {
        songs.findById(id)
                .filter(song -> song.run() != null && song.run().startedAt().isBefore(limit)) // not a newer run
                .ifPresent(song -> {
                    songs.save(song.analysisFailed("The word analysis gave no answer in time. Analyse the song again."));
                    log.warn("Song {} got no answer since {}", song.slug().value(), song.run().startedAt());
                });
    }

    private Optional<Song> waitingFor(UUID runId, UUID songId) {
        Optional<Song> song = songs.findById(songId).filter(s -> s.isInRun(runId));
        if (song.isEmpty()) {
            log.info("Ignoring an answer of run {} for song {}, which isn't waiting for it", runId, songId);
        }
        return song;
    }
}
