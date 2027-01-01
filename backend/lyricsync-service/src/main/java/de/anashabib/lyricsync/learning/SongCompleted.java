package de.anashabib.lyricsync.learning;

import java.util.UUID;

/** A learner played a song to its end for the first time. Part of the learning module's public API, so other modules can listen to it. */
public record SongCompleted(UUID accountId, UUID songId) {
}
