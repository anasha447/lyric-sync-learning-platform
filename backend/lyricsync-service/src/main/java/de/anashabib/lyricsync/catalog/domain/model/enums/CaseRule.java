package de.anashabib.lyricsync.catalog.domain.model.enums;

/** What proves a case. The names are the nlp-service's; the text is all a learner reads, so it's short. */
public enum CaseRule {
    FORM("%2$s = %3$s"),
    PREPOSITION("%2$s + %3$s"),
    JOINED_PREPOSITION("%2$s = %3$s"),
    TWO_WAY_PREPOSITION("%1$s %2$s = %3$s"),
    VERB("%2$s + %3$s"),
    OBJECT("%2$s + %3$s");

    private final String text;

    CaseRule(String text) {
        this.text = text;
    }

    public String explain(String firstWord, String decidedBy, GrammarCase wordCase) {
        return text.formatted(firstWord, decidedBy, wordCase.label());
    }

    public boolean withPreposition() {
        return this == PREPOSITION || this == JOINED_PREPOSITION || this == TWO_WAY_PREPOSITION;
    }

    public boolean decidedByVerb() {
        return this == VERB || this == OBJECT;
    }
}
