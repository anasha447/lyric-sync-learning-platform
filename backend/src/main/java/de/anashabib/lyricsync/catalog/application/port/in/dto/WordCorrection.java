package de.anashabib.lyricsync.catalog.application.port.in.dto;

import java.util.List;
import java.util.UUID;

/**
 * @param entryId   null for a word that needs no meaning, such as a name or a sound
 * @param meanings  one to three of the entry's meanings, the most important first; null for those that fit the translation
 * @param wholeSong also every other place in the song with the same word
 */
public record WordCorrection(UUID entryId, List<String> meanings, boolean wholeSong) {
}
