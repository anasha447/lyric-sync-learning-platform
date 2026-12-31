package de.anashabib.lyricsync.statistics.application.usecase;

import de.anashabib.lyricsync.statistics.application.port.in.dto.Period;

import java.time.LocalDate;
import java.time.ZoneId;

/** One calendar for everybody. A learner's own time zone would say something about them. */
final class StatisticsDay {

    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private StatisticsDay() {
    }

    static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    static LocalDate startOf(Period period) {
        return switch (period) {
            case TODAY -> today();
            case LAST_30_DAYS -> today().minusDays(29); // today is one of them
            case TOTAL -> LocalDate.EPOCH;
        };
    }
}
