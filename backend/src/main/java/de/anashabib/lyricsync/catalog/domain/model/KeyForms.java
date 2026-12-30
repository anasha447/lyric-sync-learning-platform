package de.anashabib.lyricsync.catalog.domain.model;

/**
 * The forms a learner should know with a word, as the dictionary has them: "die Bäume" for a noun;
 * "er geht", "er ging", "er ist gegangen" for a verb. Unknown ones are null.
 */
public record KeyForms(String plural, String present, String past, String perfect) {

    public static final KeyForms NONE = new KeyForms(null, null, null, null);
}
