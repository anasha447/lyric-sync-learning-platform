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
}
