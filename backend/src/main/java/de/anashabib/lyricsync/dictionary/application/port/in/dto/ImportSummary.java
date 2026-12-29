package de.anashabib.lyricsync.dictionary.application.port.in.dto;

/** What the dictionary holds after an import. */
public record ImportSummary(long entries, long forms) {
}
