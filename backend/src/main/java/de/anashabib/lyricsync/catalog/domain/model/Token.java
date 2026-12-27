package de.anashabib.lyricsync.catalog.domain.model;

import java.util.Map;

/**
 * One word occurrence at a fixed position inside a line.
 *
 * @param charStart      where it starts in the line's text, in Java's string units; the end is exclusive
 * @param partOfSpeech   Universal POS tag, such as NOUN or VERB
 * @param morph          grammar of this occurrence: {"Case": "Dat", "Gender": "Masc"}
 * @param partnerIndex   the other half of a split separable verb in this line, or null
 * @param separableLemma set exactly when there is a partner: "anrufen" for rufe … an
 */
public record Token(
        int index,
        String surface,
        int charStart,
        int charEnd,
        String lemma,
        String partOfSpeech,
        Map<String, String> morph,
        Integer partnerIndex,
        String separableLemma
) {
    public Token {
        if (surface == null || surface.isEmpty() || lemma == null || partOfSpeech == null) {
            throw new IllegalArgumentException("Token " + index + " needs a text, a lemma and a part of speech");
        }
        if (charStart < 0 || charEnd <= charStart) {
            throw new IllegalArgumentException("'" + surface + "' can't be at " + charStart + "–" + charEnd);
        }
        if ((partnerIndex == null) != (separableLemma == null)) {
            throw new IllegalArgumentException("'" + surface + "' needs both a partner and a separable lemma, or neither");
        }
        morph = morph == null ? Map.of() : Map.copyOf(morph);
    }
}
