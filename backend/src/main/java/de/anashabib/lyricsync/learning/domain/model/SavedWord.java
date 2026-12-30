package de.anashabib.lyricsync.learning.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A dictionary entry a learner chose to review.
 *
 * @param lineIds the lines it was heard in, the newest first
 */
public record SavedWord(UUID id, UUID entryId, Instant savedAt, List<UUID> lineIds) {

    public SavedWord {
        lineIds = List.copyOf(lineIds);
    }
}
