package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.Recall;

import java.time.LocalDate;
import java.util.List;

/**
 * How well a learner knows a word, and when it comes back. Every time it is known the break gets longer; after a hint it stays as long as it was; a missed word starts again.
 *
 * @param known how often the learner knew it without missing it in between
 * @param dueOn the learner's day it comes back; null once it is learned
 */
public record ReviewProgress(int known, LocalDate dueOn) {

    private static final List<Integer> BREAKS = List.of(3, 7, 14, 30);

    public static ReviewProgress start(LocalDate today) {
        return new ReviewProgress(0, today);
    }

    public ReviewProgress answer(Recall recall, LocalDate today) {
        return switch (recall) {
            case KNOWN -> {
                Integer days = daysIfKnown();
                yield new ReviewProgress(known + 1, days == null ? null : today.plusDays(days));
            }
            case HELPED -> new ReviewProgress(known, today.plusDays(known == 0 ? 1 : BREAKS.get(known - 1)));
            case MISSED -> new ReviewProgress(0, today.plusDays(1));
        };
    }

    /** The break after the next time it is known; null if the word is learned then. */
    public Integer daysIfKnown() {
        return known < BREAKS.size() ? BREAKS.get(known) : null;
    }

    public boolean learned() {
        return dueOn == null;
    }

    public boolean isDue(LocalDate today) {
        return !learned() && !dueOn.isAfter(today);
    }
}
