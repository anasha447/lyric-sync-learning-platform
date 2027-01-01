package de.anashabib.lyricsync.identity.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Remembers a Google sign-in while the learner types the password. Signed, so nobody can write their own. */
public interface GoogleProofs {

    String create(Proof proof, Instant now);

    /** Empty if it is too old, or not from us. */
    Optional<Proof> read(String text);

    record Proof(UUID accountId, String googleId, boolean keepSignedIn) {
    }
}
