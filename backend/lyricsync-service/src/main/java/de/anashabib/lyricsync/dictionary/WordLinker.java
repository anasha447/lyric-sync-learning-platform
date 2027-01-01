package de.anashabib.lyricsync.dictionary;

import java.util.List;
import java.util.Optional;

/** Finds the dictionary entry behind each word of a text. Part of the dictionary module's public API. */
public interface WordLinker {

    /**
     * One answer per word, in the same order; empty for a word the dictionary doesn't have.
     * Both halves of a split verb get the entry of the whole verb. If there is none, each gets its own.
     */
    List<Optional<LinkedWord>> link(List<WordToLink> words);
}
