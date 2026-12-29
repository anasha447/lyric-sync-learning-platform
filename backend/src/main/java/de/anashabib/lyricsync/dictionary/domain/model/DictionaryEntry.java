package de.anashabib.lyricsync.dictionary.domain.model;

import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import java.util.List;
import java.util.Objects;

/**
 * A headword with its part of speech, gender and English meanings, most common first.
 * Lemma, part of speech and gender identify it: das Band (ribbon), der Band (volume) and
 * die Band (music group) are three entries.
 *
 * @param gender only for nouns, and null for those without one, such as Leute (plural only)
 */
public record DictionaryEntry(String lemma, PartOfSpeech partOfSpeech, Gender gender, List<String> meanings) {

    public DictionaryEntry {
        Objects.requireNonNull(partOfSpeech, "partOfSpeech");
        if (lemma == null || lemma.isBlank()) {
            throw new IllegalArgumentException("A dictionary entry needs a lemma");
        }
        if (meanings == null || meanings.isEmpty()) {
            throw new IllegalArgumentException("'" + lemma + "' has no meanings");
        }
        if (gender != null && !partOfSpeech.hasGender()) {
            throw new IllegalArgumentException("'" + lemma + "' is a " + partOfSpeech + " and can't have a gender");
        }
        meanings = List.copyOf(meanings);
    }
}
