package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongCorrected;
import de.anashabib.lyricsync.catalog.application.port.in.CheckCasesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCases;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort.StoredCase;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class CheckCasesService implements CheckCasesUseCase {

    private final SongRepositoryPort songs;
    private final CaseRepositoryPort cases;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(readOnly = true)
    public Optional<SongCases> cases(UUID songId) {
        return songs.findById(songId).map(this::casesOf);
    }

    @Override
    @Transactional
    public Optional<SongCases> decide(UUID caseId, CaseDecision decision) {
        return cases.songOf(caseId).flatMap(songs::findById).map(song -> change(song, () -> cases.decide(caseId, decision)));
    }

    @Override
    @Transactional
    public Optional<SongCases> confirmAll(UUID songId, boolean unchecked) {
        return songs.findById(songId).map(song -> change(song, () -> cases.confirmOpen(songId, unchecked)));
    }

    private SongCases change(Song song, Runnable change) {
        if (song.status() == SongStatus.PROCESSING) {
            throw new IllegalStateException("The song is being analysed. Check its cases when that is done");
        }
        change.run();
        if (song.status() == SongStatus.PUBLISHED) {
            events.publishEvent(new SongCorrected(song.id(), song.slug().value()));
        }
        return casesOf(song);
    }

    private SongCases casesOf(Song song) {
        Map<Integer, List<StoredCase>> stored = cases.findBySong(song.id());
        int open = (int) stored.values().stream().flatMap(List::stream).filter(found -> found.decision() == null).count();
        return new SongCases(song.id(), open, song.lines().stream()
                .filter(line -> stored.containsKey(line.lineIndex()))
                .map(line -> new SongCases.Line(line.id(), line.lineIndex(), line.rawText(),
                        stored.get(line.lineIndex()).stream().map(CheckCasesService::group).toList()))
                .toList());
    }

    private static SongCases.Group group(StoredCase stored) {
        var group = stored.group();
        return new SongCases.Group(stored.id(), group.surface(), group.charStart(), group.charEnd(), group.wordCase(),
                group.rule(), group.decidedBy(), group.secondOpinion(), stored.decision(), stored.explanation());
    }
}
