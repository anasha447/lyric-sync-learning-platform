package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.LearnerChange;

import java.util.Collection;
import java.util.UUID;

/**
 * Everything about one's own learner. The first call for an account creates the learner if the news about the
 * new account isn't here yet: it comes through RabbitMQ, and the browser can be faster.
 */
public interface LearnerUseCase {

    /** Doing it twice changes nothing. */
    void create(UUID accountId);

    Learner get(UUID accountId);

    Learner change(UUID accountId, LearnerChange change);

    /** Takes over what a guest did before signing up. Only the first call does something; songs we don't have are skipped. */
    Learner importGuest(UUID accountId, LearnerChange answers, Collection<UUID> completedSongs, Collection<StartedSong> startedSongs);

    /** @return false if there is no such song in the library */
    boolean completeSong(UUID accountId, UUID songId);
}
