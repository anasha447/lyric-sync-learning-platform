package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** @param guestDataTakenOverAt null if there was none */
public record ExportResponse(Instant exportedAt, Map<String, Object> account, LearnerResponse learner, Instant learnerSince,
                             Instant guestDataTakenOverAt, List<LearnerExport.FinishedSong> finishedSongs, List<LocalDate> daysWithASong,
                             List<LearnerExport.Word> savedWords, List<LearnerExport.Review> reviews,
                             List<LearnerExport.Favourite> favourites, List<LearnerExport.Started> startedSongs,
                             List<LearnerExport.Played> playedSongs) {

    public static ExportResponse from(LearnerExport export) {
        return new ExportResponse(export.exportedAt(), export.account(), LearnerResponse.from(export.learner()), export.learner().createdAt(),
                export.learner().guestImportedAt(), export.finishedSongs(), export.songDays(), export.savedWords(), export.reviews(),
                export.favourites(), export.startedSongs(), export.playedSongs());
    }
}
