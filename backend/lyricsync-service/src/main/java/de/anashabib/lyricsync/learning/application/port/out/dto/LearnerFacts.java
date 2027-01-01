package de.anashabib.lyricsync.learning.application.port.out.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * What an admin sees of one learner, with song ids only: titles belong to the catalog.
 *
 * @param lastActiveOn  the last day with a finished song or an answered review; null if there is none
 * @param finishedSongs the most often finished first
 */
public record LearnerFacts(String displayName, String level, List<String> learningReasons, LocalDate lastActiveOn,
                           int savedWords, int favourites, List<FinishedSong> finishedSongs) {

    public record FinishedSong(UUID songId, int times, Instant firstTime) {
    }

    /** Somebody who signed up a moment ago: the news about the account isn't here yet. */
    public static LearnerFacts none() {
        return new LearnerFacts(null, null, List.of(), null, 0, 0, List.of());
    }
}
