package de.anashabib.lyricsync.learning.application.port.out.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An account as the identity-service describes it to an admin.
 *
 * @param signsInWith PASSWORD, GOOGLE or both
 */
public record AccountOverview(UUID id, String email, boolean emailConfirmed, String role, List<String> signsInWith, Instant createdAt) {
}
