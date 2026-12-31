package de.anashabib.lyricsync.catalog.domain.model.enums;

/** What an admin says about a group of words. NONE: learners see no case there. */
public enum CaseDecision {
    AKKUSATIV,
    DATIV,
    NONE;

    /** Null for NONE. */
    public GrammarCase wordCase() {
        return this == NONE ? null : GrammarCase.valueOf(name());
    }

    public static CaseDecision of(GrammarCase wordCase) {
        return valueOf(wordCase.name());
    }
}
