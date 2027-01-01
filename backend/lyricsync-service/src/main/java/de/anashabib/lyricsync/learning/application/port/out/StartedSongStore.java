package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StartedSongStore {

    /** Without the removed ones, the last played first. */
    List<StartedSong> of(UUID accountId);

    /** Adds the song or moves it to the top, unless the learner completed it, or removed it after this time. */
    void played(UUID accountId, StartedSong song, Instant removedBefore);

    /** From the time as a guest. What the account already has stays as it is. */
    void addMissing(UUID accountId, Collection<StartedSong> songs);

    /** Deletes all but the last played ones. */
    void keepNewest(UUID accountId, int most);

    void remove(UUID accountId, UUID songId, Instant now);

    void restore(UUID accountId, UUID songId);

    /** The learner completed it, so it leaves the list for good. */
    void completed(UUID accountId, UUID songId);

    void forgetRemovalsBefore(Instant time);
}
