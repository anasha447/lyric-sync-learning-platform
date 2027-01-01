package de.anashabib.lyricsync.learning.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * A word that comes back for review.
 *
 * @param saved   false if it was only picked from a played song
 * @param lineIds the lines it was heard in, the newest first
 * @param reviews how often it was answered
 */
public record ReviewCard(UUID id, UUID entryId, ReviewProgress progress, boolean saved, List<UUID> lineIds, int reviews) {

    public ReviewCard {
        lineIds = List.copyOf(lineIds);
    }

    public boolean isNew() {
        return reviews == 0;
    }

    public boolean wasMissed() {
        return !isNew() && progress.known() == 0;
    }

    /** Takes turns, so a word isn't always heard in the same line. */
    public UUID lineFrom(List<UUID> visible) {
        return visible.get(reviews % visible.size());
    }
}
