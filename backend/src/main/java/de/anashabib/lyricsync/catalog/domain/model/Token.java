package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.MatchStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One word occurrence at a fixed position inside a line.
 *
 * @param charStart      where it starts in the line's text, in Java's string units; the end is exclusive
 * @param partOfSpeech   Universal POS tag, such as NOUN or VERB
 * @param morph          grammar of this occurrence: {"Case": "Dat", "Gender": "Masc"}
 * @param partnerIndex   the other half of a split separable verb in this line, or null
 * @param separableLemma set exactly when there is a partner: "anrufen" for rufe … an
 * @param dictionaryEntryId the entry with its meanings, or null while the token is Unmatched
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
        String separableLemma,
        UUID dictionaryEntryId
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

    public MatchStatus matchStatus() {
        return dictionaryEntryId == null ? MatchStatus.UNMATCHED : MatchStatus.MATCHED;
    }

    /** The same word on its own, no longer half of a split verb. */
    public Token withoutPartner() {
        return new Token(index, surface, charStart, charEnd, lemma, partOfSpeech, morph, null, null, dictionaryEntryId);
    }

    /**
     * The dictionary knows base forms and genders better than the analysis, so its answer replaces the guess.
     *
     * @param gender as in {@link #morph}: Masc, Fem or Neut; null keeps what the analysis found
     */
    public Token linkedTo(UUID entryId, String entryLemma, String gender) {
        Map<String, String> grammar = new HashMap<>(morph);
        if (gender != null) {
            grammar.put("Gender", gender);
        }
        boolean split = partnerIndex != null; // rufe keeps "rufen"; the entry is about "anrufen"
        return new Token(index, surface, charStart, charEnd, split ? lemma : entryLemma, partOfSpeech, grammar,
                partnerIndex, split ? entryLemma : null, entryId);
    }
}
