package de.anashabib.lyricsync.identity.adapter.in.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Without a client id there is no Google login, and the button is hidden. The addresses change only in tests. */
@ConfigurationProperties("app.google")
record GoogleSettings(String clientId, String clientSecret, String authorizationUri, String tokenUri, String keysUri, String issuer) {

    GoogleSettings {
        if (clientId.isBlank() != clientSecret.isBlank()) {
            throw new IllegalStateException("GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET belong together: set both or none");
        }
    }

    boolean enabled() {
        return !clientId.isBlank();
    }

    @Override
    public String toString() {
        return "GoogleSettings[enabled=" + enabled() + "]";
    }
}
