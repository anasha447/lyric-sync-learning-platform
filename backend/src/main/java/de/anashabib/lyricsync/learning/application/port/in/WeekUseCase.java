package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.Week;

import java.util.UUID;

public interface WeekUseCase {

    /** Today's goal and how the last days went, in the learner's own days. */
    Week get(UUID accountId);
}
