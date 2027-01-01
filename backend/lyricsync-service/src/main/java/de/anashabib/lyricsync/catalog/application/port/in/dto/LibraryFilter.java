package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.Set;
import java.util.UUID;

/**
 * Which published songs, and in which order.
 *
 * @param level    null for every level
 * @param category null for every song
 * @param without  songs to leave out, for a list that belongs to one person
 */
public record LibraryFilter(CefrLevel level, Slug category, SongOrder order, Set<UUID> without) {

    public LibraryFilter {
        without = Set.copyOf(without);
    }

    public LibraryFilter(CefrLevel level, Slug category, SongOrder order) {
        this(level, category, order, Set.of());
    }
}
