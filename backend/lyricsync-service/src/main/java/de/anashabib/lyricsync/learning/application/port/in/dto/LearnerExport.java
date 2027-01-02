package de.anashabib.lyricsync.learning.application.port.in.dto;

import de.anashabib.lyricsync.learning.domain.model.Learner;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * @param account   as the identity-service gives it
 * @param songDays  the days on which a song was finished
 */
public record LearnerExport(Instant exportedAt, Map<String, Object> account, Learner learner, List<FinishedSong> finishedSongs,
                            List<LocalDate> songDays, List<Word> savedWords, List<Review> reviews, List<Favourite> favourites,
                            List<Started> startedSongs, List<Played> playedSongs) {

    /** @param title null if the song doesn't exist any more */
    public record FinishedSong(UUID songId, String title, Instant firstTime, int times) {
    }

    /** @param title null if the song doesn't exist any more */
    public record Favourite(UUID songId, String title, Instant addedAt) {
    }

    /**
     * @param title     null if the song doesn't exist any more
     * @param removedAt null while it is under "Continue listening"
     */
    public record Started(UUID songId, String title, int positionMs, Instant playedAt, Instant removedAt) {
    }

    /** @param title null if the song doesn't exist any more */
    public record Played(UUID songId, String title, LocalDate lastOn) {
    }

    /** @param word null if the dictionary doesn't have it any more */
    public record Word(String word, Instant savedAt, List<Heard> heardIn) {
    }

    public record Heard(UUID songId, String title, UUID lineId, Instant savedAt) {
    }

    /**
     * @param exercises     word cards and "Fill the gap", each with its own progress
     * @param pickedFrom    the song it was picked from; null for a saved word
     */
    public record Review(String word, List<Progress> exercises, String pickedFrom, Instant createdAt, List<Answer> answers) {
    }

    /**
     * @param exercise    CARD or GAP
     * @param knownInARow five means learned
     * @param nextOn      null once it is learned
     * @param removedAt   null while it comes back
     */
    public record Progress(String exercise, int knownInARow, LocalDate nextOn, Instant removedAt) {
    }

    public record Answer(String exercise, LocalDate day, boolean known, boolean helped, String mistake, Instant answeredAt) {
    }
}
