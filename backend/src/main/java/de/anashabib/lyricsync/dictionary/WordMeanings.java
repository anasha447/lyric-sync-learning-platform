package de.anashabib.lyricsync.dictionary;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a learner reads about a word. Part of the dictionary module's public API. */
public interface WordMeanings {

    /** The words behind these entry ids, all in one query. An id without an entry is missing from the map. */
    Map<UUID, Word> of(Collection<UUID> entryIds);

    /**
     * @param lemma        the base form: "gehen"
     * @param gender       MASCULINE, FEMININE or NEUTER for a noun, otherwise null
     * @param partOfSpeech the word type: NOUN, VERB, PREPOSITION, …
     * @param meanings     one to three, the most important first
     */
    record Word(String lemma, String gender, String partOfSpeech, List<String> meanings, Forms forms) {
    }

    /** Ready to read: "die Bäume" for a noun; "er geht", "er ging", "er ist gegangen" for a verb. Unknown ones are null. */
    record Forms(String plural, String present, String past, String perfect) {
    }
}
