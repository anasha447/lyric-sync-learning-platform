package de.anashabib.lyricsync.dictionary.application.port.in;

/** What the dictionary holds after an import. */
public record ImportSummary(long entries, long forms) {
}
