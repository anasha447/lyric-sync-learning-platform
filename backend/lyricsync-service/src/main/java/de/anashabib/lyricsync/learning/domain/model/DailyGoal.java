package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.DayState;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a learner did on their days. One finished song or three reviewed words make a day done.
 *
 * @param firstDay the day the learner signed up
 * @param songDays days with a finished song
 * @param words    how many words were reviewed on a day
 */
public record DailyGoal(LocalDate firstDay, Set<LocalDate> songDays, Map<LocalDate, Integer> words) {

    public static final int WORDS = 3;
    public static final int DAYS_SHOWN = 7;
    private static final int SUMMARY_DAYS = 3;

    public record Day(LocalDate date, DayState state) {
    }

    /** From start to end, both included. */
    public record Period(LocalDate start, LocalDate end) {
    }

    public boolean isDone(LocalDate day) {
        return songDays.contains(day) || wordsOn(day) >= WORDS;
    }

    public int wordsOn(LocalDate day) {
        return words.getOrDefault(day, 0);
    }

    /** The last seven days, today at the end. */
    public List<Day> lastDays(LocalDate today) {
        return today.minusDays(DAYS_SHOWN - 1).datesUntil(today.plusDays(1)).map(day -> new Day(day, state(day, today))).toList();
    }

    private DayState state(LocalDate day, LocalDate today) {
        if (isDone(day)) {
            return DayState.DONE;
        }
        if (day.isBefore(firstDay)) {
            return DayState.NOT_YET_HERE;
        }
        return day.equals(today) ? DayState.OPEN : DayState.MISSED;
    }

    /** The newest three days that are over, counted from the first day on; empty before the fourth day. */
    public static Optional<Period> lastPeriod(LocalDate firstDay, LocalDate today) {
        long finished = ChronoUnit.DAYS.between(firstDay, today) / SUMMARY_DAYS;
        if (finished < 1) {
            return Optional.empty();
        }
        LocalDate end = firstDay.plusDays(finished * SUMMARY_DAYS - 1);
        return Optional.of(new Period(end.minusDays(SUMMARY_DAYS - 1), end));
    }
}
