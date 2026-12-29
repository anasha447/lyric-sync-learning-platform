package de.anashabib.lyricsync.dictionary.domain.model;

import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import java.util.List;

/** One word as the import source describes it. */
public sealed interface SourceWord {

    List<WordForm> forms();

    /** A word with its own meanings. */
    record Headword(DictionaryEntry entry, List<WordForm> forms) implements SourceWord {
        public Headword {
            forms = List.copyOf(forms);
        }
    }

    /** Spellings the source explains only through another word: ging and gehn, both of gehen. */
    record Variant(String lemma, PartOfSpeech partOfSpeech, List<WordForm> forms) implements SourceWord {
        public Variant {
            forms = List.copyOf(forms);
        }
    }
}
