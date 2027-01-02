package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import de.anashabib.lyricsync.learning.domain.model.enums.Mistake;
import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * @param recall  "Easy" is KNOWN, "Hard" is MISSED; a gap solved after a hint is HELPED
 * @param mistake the first one in a gap, null if there was none
 */
public record AnswerRequest(@NotNull Recall recall, Mistake mistake) {

    @AssertTrue(message = "a known word has no mistake")
    boolean isMistakeOnlyIfNotKnown() {
        return recall != Recall.KNOWN || mistake == null;
    }
}
