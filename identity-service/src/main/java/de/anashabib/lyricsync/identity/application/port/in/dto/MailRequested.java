package de.anashabib.lyricsync.identity.application.port.in.dto;

import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

import java.time.Instant;
import java.util.UUID;

/**
 * Somebody wants a mail. It waits in the outbox until the mail is sent, so none gets lost while the mail
 * service is down. It holds no token, because the outbox is readable.
 */
public record MailRequested(UUID id, String email, MailPurpose purpose, Instant requestedAt) {

    public static MailRequested now(String email, MailPurpose purpose, Instant now) {
        return new MailRequested(UUID.randomUUID(), email, purpose, now);
    }
}
