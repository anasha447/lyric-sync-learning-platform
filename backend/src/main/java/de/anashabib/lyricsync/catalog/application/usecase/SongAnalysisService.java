package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongIngested;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.model.SongStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SongAnalysisService implements ManageSongUseCase, RecordAnalysisUseCase {

    private final SongRepositoryPort songs;
    private final TokenRepositoryPort tokens;
    private final DictionaryPort dictionary;
    private final LineTranslator translator;
    private final TransactionOperations transaction;
    private final ApplicationEventPublisher events;

    @Override
    public Optional<Song> find(UUID id) {
        return songs.findById(id);
    }

    @Override
    @Transactional
    public Optional<Song> analyze(UUID id) {
        return songs.findById(id).map(song -> {
            Song submitted = songs.save(song.submitForAnalysis());
            events.publishEvent(ingested(submitted));
            return submitted;
        });
    }

    @Override
    public void succeeded(SongAnalysis analysis) {
        // The translations come first and are saved on their own: no waiting for another service while holding
        // database locks, and when storing the tokens fails and is tried again, no line is paid for twice.
        beingAnalysed(analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            translator.translate(song);
        });
        transaction.executeWithoutResult(status -> store(analysis));
    }

    private void store(SongAnalysis analysis) {
        beingAnalysed(analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            tokens.replace(song, dictionary.link(analysis));
            songs.save(song.analysisSucceeded());
            log.info("Song {} analysed", song.slug().value());
        });
    }

    @Override
    @Transactional
    public void failed(UUID songId, String reason) {
        beingAnalysed(songId).ifPresent(song -> {
            songs.save(song.analysisFailed(reason));
            log.warn("Analysing song {} failed: {}", song.slug().value(), reason);
        });
    }

    private Optional<Song> beingAnalysed(UUID songId) {
        Optional<Song> song = songs.findById(songId).filter(s -> s.status() == SongStatus.PROCESSING);
        if (song.isEmpty()) {
            log.info("Ignoring an analysis for song {}, which isn't waiting for one", songId);
        }
        return song;
    }

    static SongIngested ingested(Song song) {
        return new SongIngested(song.id(), song.lines().stream()
                .filter(line -> !line.instrumental())
                .map(SongAnalysisService::toAnalyse)
                .toList());
    }

    private static SongIngested.Line toAnalyse(SongLine line) {
        return new SongIngested.Line(line.lineIndex(), line.rawText());
    }
}
