package de.anashabib.lyricsync.learning.application.port.in.dto;

import de.anashabib.lyricsync.learning.domain.model.enums.DayState;

import java.time.LocalDate;
import java.util.List;

/**
 * @param days    the last seven, today at the end
 * @param learned words that no longer come back
 * @param summary null before the fourth day, and if no word was reviewed in that time
 */
public record Week(Today today, List<Day> days, int learned, Summary summary) {

    /** @param done one finished song or enough reviewed words */
    public record Today(boolean done, boolean songFinished, int reviewedWords, int wordsNeeded) {
    }

    public record Day(LocalDate date, DayState state) {
    }

    /** The newest three days that are over. Each word counts once, by its last answer. */
    public record Summary(LocalDate start, LocalDate end, int known, int notYet) {
    }
}
