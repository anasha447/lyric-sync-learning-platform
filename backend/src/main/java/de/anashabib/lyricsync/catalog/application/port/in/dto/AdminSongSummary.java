package de.anashabib.lyricsync.catalog.application.port.in.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of the admin's list.
 *
 * @param level         null until the admin sets it
 * @param failureReason null unless the analysis failed
 * @param coverKey      null when the song uses generated artwork
 */
public record AdminSongSummary(UUID id, String slug, String title, String artist, String level, String status,
                               String failureReason, int durationMs, int unmatchedWords, String coverKey, Instant createdAt) {
}
