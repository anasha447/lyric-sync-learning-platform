package de.anashabib.lyricsync.identity.domain.model.enums;

import java.time.Duration;

/** Why we write to somebody, and how long the link in that mail works. */
public enum MailPurpose {

    CONFIRM_EMAIL(Duration.ofDays(3)),
    /** Shorter: whoever has this link can take over the account. */
    RESET_PASSWORD(Duration.ofHours(1));

    private final Duration linkLifetime;

    MailPurpose(Duration linkLifetime) {
        this.linkLifetime = linkLifetime;
    }

    public Duration linkLifetime() {
        return linkLifetime;
    }
}
