package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCorrection;
import jakarta.validation.constraints.Size;

/** A missing field stays as it is. The lengths are the same as for an upload. */
public record CorrectSongRequest(
        @Size(max = 255, message = "is longer than 255 characters") String title,
        @Size(max = 255, message = "is longer than 255 characters") String artistName,
        String level,
        String licenseType,
        @Size(max = 2000, message = "is longer than 2000 characters") String licenseNote
) {
    public SongCorrection toCorrection() {
        return new SongCorrection(title, artistName, level, licenseType, licenseNote);
    }
}
