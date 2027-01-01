package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

/**
 * Which published songs, and in which order.
 *
 * @param level    null for every level
 * @param category null for every song
 */
public record LibraryFilter(CefrLevel level, Slug category, SongOrder order) {
}
