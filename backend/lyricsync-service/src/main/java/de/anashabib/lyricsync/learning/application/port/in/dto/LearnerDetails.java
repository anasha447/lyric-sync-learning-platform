package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * One learner, for the admin.
 *
 * @param signsInWith   PASSWORD, GOOGLE or both
 * @param lastActiveOn  the last day with a finished song or an answered review; null if there is none
 * @param finishedSongs the most often finished first
 */
public record LearnerDetails(UUID id, String email, boolean emailConfirmed, String role, List<String> signsInWith, Instant joinedAt,
                             String displayName, String level, List<String> learningReasons, LocalDate lastActiveOn,
                             int savedWords, int favourites, List<FinishedSong> finishedSongs) {

    /** @param title null if the song doesn't exist any more */
    public record FinishedSong(UUID songId, String title, int times, Instant firstTime) {
    }
}
