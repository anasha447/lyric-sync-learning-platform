package de.anashabib.lyricsync.identity.domain.model;

import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * @param passwordHash null for an account that only uses Google
 * @param googleId     Google's permanent id of this person; null without Google
 */
public record Account(UUID id, EmailAddress email, String passwordHash, String googleId, Role role, boolean emailVerified, Instant createdAt) {

    public static Account signUp(EmailAddress email, String passwordHash, Instant now) {
        return new Account(UUID.randomUUID(), email, passwordHash, null, Role.MEMBER, false, now);
    }

    /** Google has already confirmed the address. */
    public static Account withGoogle(EmailAddress email, String googleId, Instant now) {
        return new Account(UUID.randomUUID(), email, null, googleId, Role.MEMBER, true, now);
    }
}
