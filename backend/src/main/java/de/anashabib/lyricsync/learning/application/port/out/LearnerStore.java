package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.domain.model.Learner;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface LearnerStore {

    /**
     * Does nothing if the account already has a learner.
     *
     * @throws AccountDeletedException if the account was deleted
     */
    void add(Learner learner);

    /** @throws AccountDeletedException if the learner is gone since a moment ago; so do the methods below */
    Learner get(UUID accountId);

    /** Like get, but a second change at the same moment waits until this transaction ends. */
    Learner getToChange(UUID accountId);

    void save(Learner learner);

    /**
     * Counts one more time for this song.
     *
     * @return true if it is the first time
     */
    boolean finishSong(UUID accountId, UUID songId, Instant now);

    /**
     * From the time as a guest. A song that was already completed keeps its first time and its number of times.
     *
     * @return the songs completed for the first time
     */
    Set<UUID> addCompletions(UUID accountId, Collection<UUID> songIds, Instant now);

    Set<UUID> completedSongs(UUID accountId);

    /** With everything that belongs to the learner. The account stays marked, so nothing brings the learner back. */
    void delete(UUID accountId, Instant now);

    void forgetDeletionsBefore(Instant time);
}
