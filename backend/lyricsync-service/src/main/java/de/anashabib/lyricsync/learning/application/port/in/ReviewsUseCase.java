package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
import de.anashabib.lyricsync.learning.domain.model.enums.Mistake;
import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
import de.anashabib.lyricsync.learning.application.port.in.dto.SongsToHear;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewCounts;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewResult;

import java.util.Optional;
import java.util.UUID;

/** One's own words to review. Somebody else's look as if they didn't exist. */
public interface ReviewsUseCase {

    /**
     * Picks today's new words first. Missed words, waiting ones and new ones, five new ones at most, in a mixed order.
     * A word that waits in both exercises is only in one of them, a day each. Without words that learners can't hear in any line right now.
     */
    DueReviews due(UUID accountId, Exercise exercise, int limit);

    /** Counts the words that wait, and today's new ones before they are picked. */
    ReviewCounts count(UUID accountId);

    /** Five more new words, also if today's were already picked: from the played songs, then random ones from the library. */
    DueReviews more(UUID accountId, Exercise exercise, int limit);

    /** Like due, but one or two words that were never answered make room for others of their song. Saved words stay. */
    DueReviews again(UUID accountId, Exercise exercise, int limit);

    SongsToHear songs(UUID accountId);

    /** A word that isn't due any more keeps its day, so a double click counts once. Empty if there is no such word. */
    Optional<ReviewResult> answer(UUID accountId, UUID cardId, Exercise exercise, Recall recall, Mistake mistake);

    /** Takes back today's answer. @return false if there is none */
    boolean undo(UUID accountId, UUID cardId, Exercise exercise);

    /** The word leaves this exercise and never comes back to it by itself, only by saving it again. @return false if there is no such word */
    boolean remove(UUID accountId, UUID cardId, Exercise exercise);
}
