package de.anashabib.lyricsync.catalog.adapter.out.persistence.repository;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.UUID;

/** Filled straight from the query with a JPQL constructor expression, no entities loaded. */
public record PublishedSongRow(UUID id, String slug, String title, String artistName, CefrLevel level, int durationMs,
                               String coverKey) {
}
