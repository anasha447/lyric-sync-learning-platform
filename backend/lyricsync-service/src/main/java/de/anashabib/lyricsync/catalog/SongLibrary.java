package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The library for one person, without some of its songs. Part of the catalog module's public API. */
public interface SongLibrary {

    /**
     * @param level    A1, A2, B1 or B2; null for every level
     * @param category the slug of a category; null for every song
     * @param order    a code of {@link SongOrder}
     * @throws IllegalArgumentException if one of them isn't valid; the message says which
     */
    Page without(Collection<UUID> songIds, String level, String category, String order, int page);

    record Page(List<PublishedSongs.Card> items, int page, int size, long totalItems, int totalPages) {
    }
}
