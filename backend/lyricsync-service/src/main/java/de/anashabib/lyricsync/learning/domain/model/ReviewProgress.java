package de.anashabib.lyricsync.learning.domain.model;

import java.time.LocalDate;
import java.util.List;

/**
 * How well a learner knows a word, and when it comes back. Every "I know it" makes the break longer; "not yet" starts again.
 *
 * @param known how often in a row the learner knew it
 * @param dueOn the learner's day it comes back; null once it is learned
 */
public record ReviewProgress(int known, LocalDate dueOn) {

    private static final List<Integer> BREAKS = List.of(3, 7, 14, 30);

    public static ReviewProgress start(LocalDate today) {
        return new ReviewProgress(0, today);
    }

    public ReviewProgress answer(boolean knewIt, LocalDate today) {
        if (!knewIt) {
            return new ReviewProgress(0, today.plusDays(1));
        }
        Integer days = daysIfKnown();
        return new ReviewProgress(known + 1, days == null ? null : today.plusDays(days));
    }

    /** The break after the next "I know it"; null if the word is learned then. */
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
