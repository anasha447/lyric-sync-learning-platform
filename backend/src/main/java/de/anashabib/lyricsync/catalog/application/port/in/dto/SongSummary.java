package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.UUID;

/**
 * One row of the library: enough for a song card, no lines.
 *
 * @param coverKey null when the song uses generated artwork
 */
public record SongSummary(UUID id, String slug, String title, String artistName, CefrLevel level, int durationMs,
                          String coverKey) {
}
