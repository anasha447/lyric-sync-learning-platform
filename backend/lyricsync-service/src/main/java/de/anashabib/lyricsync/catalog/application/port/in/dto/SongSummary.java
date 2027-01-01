package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.List;
import java.util.UUID;

/**
 * One row of the library: enough for a song card, no lines.
 *
 * @param coverKey   null when the song uses generated artwork
 * @param categories by name; the card may show one of them
 */
public record SongSummary(UUID id, String slug, String title, String artistName, CefrLevel level, int durationMs,
                          String coverKey, List<Category> categories) {
}
