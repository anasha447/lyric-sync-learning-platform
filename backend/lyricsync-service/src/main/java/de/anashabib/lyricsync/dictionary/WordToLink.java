package de.anashabib.lyricsync.dictionary;

/**
 * A word as it stands in a line, with what the analysis thinks it is.
 *
 * @param universalTag Universal POS tag: NOUN, VERB, …
 * @param gender       MASCULINE, FEMININE, NEUTER or null: what the sentence suggests
 * @param startsLine   then its capital letter says nothing about the word
 * @param separable    set for both halves of a split separable verb
 */
public record WordToLink(String surface, String lemma, String universalTag, String gender, boolean startsLine,
                         SplitVerb separable) {

    /**
     * rufe … an.
     *
     * @param lemma       "anrufen", a best guess
     * @param verbSurface "rufe"
     * @param prefix      "an"
     */
    public record SplitVerb(String lemma, String verbSurface, String prefix) {
    }
}
