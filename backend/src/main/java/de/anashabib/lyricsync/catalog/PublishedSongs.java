package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Which songs learners can see. Part of the catalog module's public API. */
public interface PublishedSongs {

    /** Those of the given ids that are songs in the library. */
    Set<UUID> among(Collection<UUID> songIds);

    /** The same songs with their level: A1, A2, B1 or B2. */
    Map<UUID, String> levelsOf(Collection<UUID> songIds);

    /** How many songs the library has in each level. A level without songs is missing. */
    Map<String, Integer> countPerLevel();

    /** What a song card shows. A song that learners can't see is missing. */
    Map<UUID, Card> cardsOf(Collection<UUID> songIds);

    /**
     * The same fields as in the library's list.
     *
     * @param coverUrl null when the song uses generated artwork
     */
    record Card(UUID id, String slug, String title, String artist, String level, int durationMs, String coverUrl) {
    }
}
