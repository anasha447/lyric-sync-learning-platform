package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;

/**
 * Neighbouring words in a proven case, with their preposition: "durch diese Straßen".
 *
 * @param charStart like a token's: where it starts in the line's text; the end is exclusive
 * @param decidedBy the word that settles it: "durch"
 */
public record CaseGroup(int charStart, int charEnd, String surface, GrammarCase wordCase, CaseRule rule, String decidedBy) {

    public CaseGroup {
        if (charStart < 0 || charEnd <= charStart || surface == null || wordCase == null || rule == null || decidedBy == null) {
            throw new IllegalArgumentException("Not a group of words with a case: '" + surface + "' at " + charStart + "–" + charEnd);
        }
    }
}
