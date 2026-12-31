package de.anashabib.lyricsync.catalog.domain.model.enums;

/** What proves a case. The names are the nlp-service's; the text is what a learner reads. */
public enum CaseRule {
    FORM("“%1$s” can only be %2$s here."),
    PREPOSITION("“%1$s” always takes %2$s."),
    JOINED_PREPOSITION("“%1$s” has the article inside, and its form shows %2$s."),
    TWO_WAY_PREPOSITION("This preposition can take both cases. “%1$s” shows that it is %2$s here."),
    VERB("The verb “%1$s” takes %2$s."),
    OBJECT("“%1$s” is the subject, so this is the object: %2$s.");

    private final String text;

    CaseRule(String text) {
        this.text = text;
    }

    public String explain(String decidedBy, GrammarCase wordCase) {
        return text.formatted(decidedBy, wordCase.label());
    }
}
