package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;

/**
 * Neighbouring words in a proven case, with their preposition: "durch diese Straßen".
 *
 * @param charStart     like a token's: where it starts in the line's text; the end is exclusive
 * @param decidedBy     the word that settles it: "durch"; a verb in its base form
 * @param secondOpinion what the AI says; null if it wasn't asked or didn't answer
 */
public record CaseGroup(int charStart, int charEnd, String surface, GrammarCase wordCase, CaseRule rule, String decidedBy,
                        SecondOpinion secondOpinion) {

    public CaseGroup {
        if (charStart < 0 || charEnd <= charStart || surface == null || wordCase == null || rule == null || decidedBy == null) {
            throw new IllegalArgumentException("Not a group of words with a case: '" + surface + "' at " + charStart + "–" + charEnd);
        }
    }

    public CaseGroup(int charStart, int charEnd, String surface, GrammarCase wordCase, CaseRule rule, String decidedBy) {
        this(charStart, charEnd, surface, wordCase, rule, decidedBy, null);
    }

    public CaseGroup with(SecondOpinion opinion) {
        return new CaseGroup(charStart, charEnd, surface, wordCase, rule, decidedBy, opinion);
    }

    CaseGroup decidedBy(String word) {
        return new CaseGroup(charStart, charEnd, surface, wordCase, rule, word, secondOpinion);
    }

    /** One short line for learners: "durch + Akkusativ". */
    public String explanation() {
        return rule.explain(preposition(), decidedBy, wordCase);
    }

    /** "diese Straßen" is what has a case; "durch" has none. */
    public int startWithoutPreposition() {
        return charStart + (rule.withPreposition() ? preposition().length() + 1 : 0);
    }

    private String preposition() {
        return surface.split(" ", 2)[0];
    }
}
