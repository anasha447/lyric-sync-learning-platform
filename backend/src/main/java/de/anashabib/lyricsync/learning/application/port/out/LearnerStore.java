package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.domain.model.Learner;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface LearnerStore {

    /** Does nothing if the account already has a learner. */
    void add(Learner learner);

    Learner get(UUID accountId);

    /** Like get, but a second change at the same moment waits until this transaction ends. */
    Learner getToChange(UUID accountId);

    void save(Learner learner);

    /**
     * A song that was already completed keeps its first time.
     *
     * @return the songs completed for the first time
     */
    Set<UUID> addCompletions(UUID accountId, Collection<UUID> songIds, Instant now);

    Set<UUID> completedSongs(UUID accountId);
}
