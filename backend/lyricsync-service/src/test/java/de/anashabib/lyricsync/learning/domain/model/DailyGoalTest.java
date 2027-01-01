package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.DailyGoal.Period;
import de.anashabib.lyricsync.learning.domain.model.enums.DayState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static de.anashabib.lyricsync.learning.domain.model.enums.DayState.DONE;
import static de.anashabib.lyricsync.learning.domain.model.enums.DayState.MISSED;
import static de.anashabib.lyricsync.learning.domain.model.enums.DayState.NOT_YET_HERE;
import static de.anashabib.lyricsync.learning.domain.model.enums.DayState.OPEN;
import static org.assertj.core.api.Assertions.assertThat;

class DailyGoalTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    @Test
    void aSongOrThreeWordsMakeADayDone() {
        DailyGoal goal = new DailyGoal(TODAY.minusDays(9), Set.of(TODAY.minusDays(1)), Map.of(TODAY.minusDays(2), 3, TODAY.minusDays(3), 2));

        assertThat(goal.isDone(TODAY.minusDays(1))).isTrue();
        assertThat(goal.isDone(TODAY.minusDays(2))).isTrue();
        assertThat(goal.isDone(TODAY.minusDays(3))).isFalse();
        assertThat(goal.isDone(TODAY)).isFalse();
    }

    @Test
    void aMissedDayIsOnlyShownAndTodayIsStillOpen() {
        DailyGoal goal = new DailyGoal(TODAY.minusDays(4), Set.of(TODAY.minusDays(4), TODAY.minusDays(3), TODAY.minusDays(1)), Map.of());

        assertThat(goal.lastDays(TODAY)).extracting(DailyGoal.Day::state)
                .containsExactly(NOT_YET_HERE, NOT_YET_HERE, DONE, DONE, MISSED, DONE, OPEN);
        assertThat(goal.lastDays(TODAY)).last().isEqualTo(new DailyGoal.Day(TODAY, DayState.OPEN));
    }

    @Test
    void aSummaryComesAfterEveryThreeDays() {
        LocalDate first = LocalDate.of(2026, 12, 1);

        assertThat(DailyGoal.lastPeriod(first, first.plusDays(2))).isEmpty();
        assertThat(DailyGoal.lastPeriod(first, first.plusDays(3))).contains(new Period(first, first.plusDays(2)));
        assertThat(DailyGoal.lastPeriod(first, first.plusDays(5))).contains(new Period(first, first.plusDays(2)));
        assertThat(DailyGoal.lastPeriod(first, first.plusDays(6))).contains(new Period(first.plusDays(3), first.plusDays(5)));
    }

    @Test
    void theDayEndsAtTheLearnersMidnightAlsoWhenTheClocksChange() {
        Learner berlin = Learner.create(UUID.randomUUID(), Instant.now())
                .with(new LearnerChange(null, null, null, "Europe/Berlin", null, null, null));

        assertThat(berlin.dayOf(Instant.parse("2026-01-10T22:59:59Z"))).isEqualTo("2026-01-10"); // winter: one hour ahead
        assertThat(berlin.dayOf(Instant.parse("2026-01-10T23:00:00Z"))).isEqualTo("2026-01-11");
        // 29 March 2026 has only 23 hours: it starts in winter time and ends in summer time
        assertThat(berlin.dayOf(Instant.parse("2026-03-28T23:00:00Z"))).isEqualTo("2026-03-29");
        assertThat(berlin.dayOf(Instant.parse("2026-03-29T21:59:59Z"))).isEqualTo("2026-03-29");
        assertThat(berlin.dayOf(Instant.parse("2026-03-29T22:00:00Z"))).isEqualTo("2026-03-30");
    }
}
