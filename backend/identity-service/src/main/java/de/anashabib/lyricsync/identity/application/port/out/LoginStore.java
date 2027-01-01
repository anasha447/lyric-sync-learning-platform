package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Login;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Running logins and their refresh tokens. It stores only hashes of the tokens. */
public interface LoginStore {

    /** @param replacedAt null if this token hasn't been used yet */
    record Found(Login login, Instant replacedAt) {
    }

    void start(Login login, String refreshToken, Instant now);

    /** Nobody else can change this login until the transaction ends. */
    Optional<Found> findAndLock(String refreshToken);

    /** Saves the new end of the login, marks the old token as used and adds the new one. */
    void renew(Login login, String oldToken, String newToken, Instant now);

    void end(UUID loginId);

    void endAll(UUID accountId);

    /** Ends every login of the account except this one. */
    void endOthers(UUID accountId, UUID loginId);

    /** Deletes logins that are over, and used tokens so old that no browser has them any more. */
    int deleteOld(Instant now);
}
