package de.anashabib.lyricsync.dictionary;

import java.util.UUID;

/**
 * The entry a word belongs to.
 *
 * @param lemma  the entry's base form; for a split verb the whole verb, "anrufen"
 * @param gender MASCULINE, FEMININE, NEUTER or null: of this spelling, so das Röslein although die Rose
 */
public record LinkedWord(UUID entryId, String lemma, String gender) {
}
