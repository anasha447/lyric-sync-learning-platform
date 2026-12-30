package de.anashabib.lyricsync.identity.config;

import java.time.Duration;

/** What the backend has to know about an access token as well. */
public final class TokenSettings {

    public static final String ISSUER = "lyricsync-identity";
    public static final String AUDIENCE = "lyricsync";
    public static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(15);
    /** Enough to choose an account at Google, or to type the password. */
    public static final Duration GOOGLE_STEP_LIFETIME = Duration.ofMinutes(10);

    private TokenSettings() {
    }
}
