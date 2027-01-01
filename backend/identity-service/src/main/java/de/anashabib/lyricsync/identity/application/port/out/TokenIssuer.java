package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Account;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TokenIssuer {

    /** Signed, short-lived, and readable by the backend without asking us. */
    String accessToken(Account account, Instant now);

    /** Whose token this is; empty if it is over, or not from us. */
    Optional<UUID> accountOf(String accessToken);

    /** A random text without a meaning; only the {@link LoginStore} knows what it belongs to. */
    String refreshToken();
}
