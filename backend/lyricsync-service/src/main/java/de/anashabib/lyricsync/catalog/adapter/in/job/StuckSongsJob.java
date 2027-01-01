package de.anashabib.lyricsync.catalog.adapter.in.job;

import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** An answer can get lost, for example when the database is down while a failure is recorded. */
@Component
@RequiredArgsConstructor
class StuckSongsJob {

    private static final Duration PATIENCE = Duration.ofHours(1); // an analysis takes seconds

    private static final Duration CHECK_PATIENCE = Duration.ofMinutes(10); // two tries of a minute each

    private final RecordAnalysisUseCase recordAnalysis;
    private final CheckLyricsUseCase checkLyrics;

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT5M")
    void giveUp() {
        recordAnalysis.giveUpOnAnalysesStartedBefore(Instant.now().minus(PATIENCE));
        checkLyrics.giveUpOnChecksStartedBefore(Instant.now().minus(CHECK_PATIENCE));
    }
}
