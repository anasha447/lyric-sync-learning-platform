package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.catalog.PublishedSongs;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The songs a learner started but didn't complete. Also behind the library's filter "Not completed". */
public interface ContinueListeningUseCase {

    /** The last played first. */
    List<Started> list(UUID accountId);

    /**
     * The learner plays this song and is here now. Changes nothing for a song they completed before,
     * or removed less than 24 hours ago.
     *
     * @return false if there is no such song in the library
     * @throws IllegalArgumentException if the song isn't that long
     */
    boolean played(UUID accountId, UUID songId, int positionMs);

    void remove(UUID accountId, UUID songId);

    /** "Undo". */
    void restore(UUID accountId, UUID songId);

    /** Once the 24 hours are over, we don't need to know that a song was removed. */
    void forgetOldRemovals();

    record Started(PublishedSongs.Card song, int positionMs, Instant playedAt) {
    }
}
