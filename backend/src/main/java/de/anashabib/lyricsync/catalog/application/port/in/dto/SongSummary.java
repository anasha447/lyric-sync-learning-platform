package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.UUID;

/** One row of the library: enough for a song card, no lines. */
public record SongSummary(UUID id, String slug, String title, String artistName, CefrLevel level, int durationMs) {
}
