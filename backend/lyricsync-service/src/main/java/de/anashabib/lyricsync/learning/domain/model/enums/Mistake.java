package de.anashabib.lyricsync.learning.domain.model.enums;

/** What was wrong with the first answer in a gap. */
public enum Mistake {

    SPELLING,
    ARTICLE,
    /** The right word in another form. */
    FORM,
    /** The English meaning instead of the German word. */
    MEANING,
    OTHER
}
