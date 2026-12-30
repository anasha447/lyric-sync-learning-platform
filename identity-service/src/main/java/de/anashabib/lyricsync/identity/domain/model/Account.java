package de.anashabib.lyricsync.identity.domain.model;

import de.anashabib.lyricsync.identity.domain.model.enums.Role;

import java.time.Instant;
import java.util.UUID;

/** @param passwordHash null for an account that only uses Google */
public record Account(UUID id, EmailAddress email, String passwordHash, Role role, boolean emailVerified, Instant createdAt) {

    public static Account signUp(EmailAddress email, String passwordHash, Instant now) {
        return new Account(UUID.randomUUID(), email, passwordHash, Role.MEMBER, false, now);
    }
}
