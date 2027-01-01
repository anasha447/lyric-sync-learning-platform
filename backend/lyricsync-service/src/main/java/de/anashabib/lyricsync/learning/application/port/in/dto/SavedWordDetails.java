package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A saved word, ready to read.
 *
 * @param gender    only for nouns, otherwise null
 * @param plural    "die Bäume", for nouns; null if unknown, like the tenses of a verb: "er geht", "er ging", "er ist gegangen"
 * @param sightings in how many lines it was heard
 * @param heardIn   the newest of these lines that learners can still see; null if there is none
 */
public record SavedWordDetails(UUID id, String lemma, String partOfSpeech, String gender, List<String> meanings,
                               String plural, String present, String past, String perfect, int sightings, Instant savedAt, HeardIn heardIn) {

    /** @param translation null if the line has none */
    public record HeardIn(String songSlug, String songTitle, String text, String translation) {
    }
}
