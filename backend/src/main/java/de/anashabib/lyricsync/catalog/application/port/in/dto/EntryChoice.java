package de.anashabib.lyricsync.catalog.application.port.in.dto;

import java.util.List;
import java.util.UUID;

/**
 * A dictionary entry an admin can link a word to.
 *
 * @param gender   MASCULINE, FEMININE, NEUTER or null
 * @param meanings all of them, not only those a learner sees
 */
public record EntryChoice(UUID id, String lemma, String partOfSpeech, String gender, List<String> meanings) {
}
