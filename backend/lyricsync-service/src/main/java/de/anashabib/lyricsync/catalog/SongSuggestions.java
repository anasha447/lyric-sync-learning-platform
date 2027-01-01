package de.anashabib.lyricsync.catalog;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** A song worth listening to. Part of the catalog module's public API. */
public interface SongSuggestions {

    /**
     * The most listened song, or the newest one while there are too few listens to compare.
     *
     * @param level   A1, A2, B1 or B2; null for every level
     * @param without songs that shouldn't be suggested
     */
    Optional<PublishedSongs.Card> next(String level, Set<UUID> without);
}
