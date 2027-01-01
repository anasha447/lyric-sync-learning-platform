package de.anashabib.lyricsync.catalog.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * One request to analyse a song. A song can be analysed several times, and answers can arrive late,
 * so each answer names the run it belongs to.
 */
public record AnalysisRun(UUID id, Instant startedAt) {

    public AnalysisRun {
        if (id == null || startedAt == null) {
            throw new IllegalArgumentException("A run needs an id and a start time");
        }
        startedAt = startedAt.truncatedTo(ChronoUnit.MICROS); // what Postgres can store
    }

    public static AnalysisRun startingAt(Instant now) {
        return new AnalysisRun(UUID.randomUUID(), now);
    }
}
