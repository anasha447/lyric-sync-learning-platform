package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewResult;

import java.util.Optional;
import java.util.UUID;

/** One's own words to review. Somebody else's look as if they didn't exist. */
public interface ReviewsUseCase {

    /** Today's words, the longest waiting first. Without words that learners can't hear in any line right now. */
    DueReviews due(UUID accountId, int limit);

    /** A word that isn't due any more keeps its day, so a double click counts once. Empty if there is no such word. */
    Optional<ReviewResult> answer(UUID accountId, UUID cardId, boolean known);

    /** Takes back today's answer. @return false if there is none */
    boolean undo(UUID accountId, UUID cardId);

    /** The word never comes back by itself, only by saving it again. @return false if there is no such word */
    boolean remove(UUID accountId, UUID cardId);
}
