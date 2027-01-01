package de.anashabib.lyricsync.dictionary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** For a person who picks the entry of a word. Part of the dictionary module's public API. */
public interface DictionarySearch {

    /** All entries this spelling can belong to, ignoring case: "ging" finds gehen. The one with the most meanings first. */
    List<FoundEntry> find(String spelling);

    /** The entry, with the gender this spelling has: das Röslein, although it is die Rose. */
    Optional<FoundEntry> entry(UUID id, String spelling);

    /**
     * @param gender   MASCULINE, FEMININE, NEUTER or null
     * @param meanings every meaning the dictionary has
     */
    record FoundEntry(UUID id, String lemma, String partOfSpeech, String gender, List<String> meanings) {
    }
}
