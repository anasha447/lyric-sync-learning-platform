package de.anashabib.lyricsync.catalog.domain.model.enums;

/** What the AI says about a group of words. OTHER: Nominativ or Genitiv. */
public enum SecondOpinion {
    AKKUSATIV,
    DATIV,
    OTHER,
    UNSURE;

    public boolean agreesWith(GrammarCase wordCase) {
        return name().equals(wordCase.name());
    }
}
