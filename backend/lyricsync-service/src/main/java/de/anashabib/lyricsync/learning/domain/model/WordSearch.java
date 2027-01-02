package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.WordKind;
import de.anashabib.lyricsync.learning.domain.model.enums.WordOrder;

import java.util.List;
import java.util.Locale;

/**
 * What a learner looks for among the saved words.
 *
 * @param text German or English, blank for everything
 * @param kind null for every kind
 */
public record WordSearch(String text, WordKind kind, WordOrder order) {

    public static final WordSearch EVERYTHING = new WordSearch("", null, WordOrder.NEWEST);

    public WordSearch {
        text = text == null ? "" : text.strip();
    }

    /** True if every word is in the list, whatever its order. */
    public boolean showsAll() {
        return text.isEmpty() && kind == null;
    }

    public boolean finds(WordKind kindOfWord, String lemma, List<String> meanings) {
        if (kind != null && kind != kindOfWord) {
            return false;
        }
        String german = switch (kindOfWord) {
            case DER, DIE, DAS -> kindOfWord.name() + " " + lemma; // "die Stadt" is what the list shows
            default -> lemma;
        };
        return contains(german) || meanings.stream().anyMatch(this::contains);
    }

    /** Most keyboards have no ä, ö, ü and ß: "Hauser" and "Haeuser" both find "Häuser". */
    private boolean contains(String where) {
        return simple(where).contains(simple(text)) || spelledOut(where).contains(spelledOut(text));
    }

    private static String simple(String text) {
        return text.toLowerCase(Locale.GERMAN).replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace("ß", "ss");
    }

    private static String spelledOut(String text) {
        return text.toLowerCase(Locale.GERMAN).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
    }
}
