package de.anashabib.lyricsync.identity;

import org.springframework.modulith.events.Externalized;

import java.util.UUID;

/** Somebody signed up. The outbox keeps it until RabbitMQ has it; the backend creates the learner from it. */
@Externalized("lyricsync::account.created")
public record AccountCreated(UUID accountId, boolean emailVerified) {
}
