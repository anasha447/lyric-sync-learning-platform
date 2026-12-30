package de.anashabib.lyricsync.identity.application.port.out;

import de.anashabib.lyricsync.identity.domain.model.Account;

import java.time.Instant;

public interface TokenIssuer {

    /** Signed, short-lived, and readable by the backend without asking us. */
    String accessToken(Account account, Instant now);

    /** A random text without a meaning; only the {@link LoginStore} knows what it belongs to. */
    String refreshToken();
}
