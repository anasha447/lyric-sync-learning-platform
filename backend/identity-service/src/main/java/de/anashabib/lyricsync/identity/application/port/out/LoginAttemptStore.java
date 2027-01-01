package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.EmailAddress;

import java.time.Duration;
import java.time.Instant;

public interface LoginAttemptStore {

    /** Counts one try. If it comes too early, it isn't counted, and the answer is how long to wait. */
    Duration count(EmailAddress email, Instant now);

    void forget(EmailAddress email);

    void deleteOld(Instant now);
}
