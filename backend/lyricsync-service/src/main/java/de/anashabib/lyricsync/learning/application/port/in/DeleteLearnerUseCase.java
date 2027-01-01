package de.anashabib.lyricsync.learning.application.port.in;

import java.util.UUID;

public interface DeleteLearnerUseCase {

    /** Deletes the learner with words, reviews and progress. Twice, or before the learner exists, does no harm. */
    void delete(UUID accountId);

    /** After 30 days nothing can bring a deleted learner back any more, so we forget the account's id too. */
    void forgetOldDeletions();
}
