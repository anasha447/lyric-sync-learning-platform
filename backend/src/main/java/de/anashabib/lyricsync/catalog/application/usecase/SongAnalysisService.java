package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.AnalysisRun;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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
            Song submitted = songs.save(song.submitForAnalysis(AnalysisRun.startingAt(Instant.now())));
            events.publishEvent(AnalysisRequest.of(submitted));
            return submitted;
        });
    }

    @Override
    public void succeeded(SongAnalysis analysis) {
        // The translations come first and are saved on their own: no waiting for another service while holding
        // database locks, and when storing the tokens fails and is tried again, no line is paid for twice.
        waitingFor(analysis.runId(), analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            translator.translate(song);
        });
        transaction.executeWithoutResult(status -> store(analysis));
    }

    private void store(SongAnalysis analysis) {
        waitingFor(analysis.runId(), analysis.songId()).ifPresent(song -> {
            analysis.requireFits(song);
            tokens.replace(song, dictionary.link(analysis));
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
