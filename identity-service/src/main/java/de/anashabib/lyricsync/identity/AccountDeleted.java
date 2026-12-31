package de.anashabib.lyricsync.identity;

import org.springframework.modulith.events.Externalized;

import java.util.UUID;

/** Somebody deleted their account. The backend then deletes everything it knows about the learner. */
@Externalized("lyricsync::account.deleted")
public record AccountDeleted(UUID accountId) {
}
