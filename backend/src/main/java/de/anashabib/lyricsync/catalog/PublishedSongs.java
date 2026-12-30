package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** Which songs learners can see. Part of the catalog module's public API. */
public interface PublishedSongs {

    /** Those of the given ids that are songs in the library. */
    Set<UUID> among(Collection<UUID> songIds);
}
