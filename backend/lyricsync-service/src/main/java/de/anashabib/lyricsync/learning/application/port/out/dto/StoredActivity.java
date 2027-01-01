package de.anashabib.lyricsync.learning.application.port.out.dto;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Progress;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Answer;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Everything a learner did, with ids only: names and titles belong to other modules. */
public record StoredActivity(List<FinishedSong> finishedSongs, List<LocalDate> songDays, List<Word> savedWords, List<Review> reviews,
                             List<Favourite> favourites, List<Started> startedSongs,
                             List<Played> playedSongs) {

    public record FinishedSong(UUID songId, Instant firstTime, int times) {
    }

    /** @param removedAt null while it is in the list */
    public record Started(UUID songId, int positionMs, Instant playedAt, Instant removedAt) {
    }

    public record Played(UUID songId, LocalDate lastOn) {
    }

    public record Favourite(UUID songId, Instant addedAt) {
    }

    public record Word(UUID id, UUID entryId, Instant savedAt, List<Heard> heardIn) {
    }

    public record Heard(UUID songId, UUID lineId, Instant savedAt) {
    }

    public record Review(UUID entryId, List<Progress> exercises, UUID songId, Instant createdAt, Instant removedAt, List<Answer> answers) {
    }
}
