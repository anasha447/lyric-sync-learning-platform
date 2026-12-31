package de.anashabib.lyricsync.catalog.application.port.in.dto;

/** What is null stays as it is. */
public record SongCorrection(String title, String artistName, String level, String licenseType, String licenseNote) {
}
