package de.anashabib.lyricsync.identity.domain.model;

import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import de.anashabib.lyricsync.identity.domain.model.enums.SignInMethod;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** What an admin sees of an account. */
public record AccountOverview(UUID id, String email, boolean emailConfirmed, Role role, Set<SignInMethod> signsInWith, Instant createdAt) {
}
