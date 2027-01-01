package de.anashabib.lyricsync.learning.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface FavouriteStore {

    /** A song that is already there keeps its time. */
    void add(UUID accountId, UUID songId, Instant now);

    void remove(UUID accountId, UUID songId);

    /** The newest first. */
    List<UUID> songsOf(UUID accountId);

    /** How many learners have each song, without who. */
    Map<UUID, Long> countPerSong();
}
