package de.anashabib.lyricsync.identity.domain.model;

import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * The proof inside a link that we mailed to somebody. It works once.
 *
 * @param usedAt null until then
 */
public record EmailToken(UUID id, UUID accountId, MailPurpose purpose, Instant createdAt, Instant expiresAt, Instant usedAt) {

    /** So that nobody can fill a stranger's inbox. */
    public static final int MAILS_PER_HOUR = 3;
    public static final Duration HOUR = Duration.ofHours(1);

    public static EmailToken create(UUID id, UUID accountId, MailPurpose purpose, Instant now) {
        return new EmailToken(id, accountId, purpose, now, now.plus(purpose.linkLifetime()), null);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isOver(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
