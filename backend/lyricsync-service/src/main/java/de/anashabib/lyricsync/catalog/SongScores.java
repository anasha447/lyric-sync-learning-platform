package de.anashabib.lyricsync.catalog;

import java.util.Map;
import java.util.UUID;

/**
 * A number per song that the library can be sorted by. The catalog only sorts: the modules that count
 * (listens, favourites) implement this, so the catalog doesn't know them.
 */
public interface SongScores {

    SongOrder order();

    /** A song without a number is missing. */
    Map<UUID, Long> scores();
}
