package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lines of songs in the library, and the words in them. Part of the catalog module's public API. */
public interface PublishedLines {

    /** Where this word stands; empty if there is no such word in the library. */
    Optional<WordPlace> placeOf(UUID tokenId);

    /** The lines with these ids, all in one query. A line that learners can't see is missing from the map. */
    Map<UUID, Line> of(Collection<UUID> lineIds);

    /** Like {@link #of}, with everything needed to play a line and to mark its words. */
    Map<UUID, Clip> clips(Collection<UUID> lineIds);

    /** Every word of a song that has a dictionary entry, in order; nothing if learners can't see the song. */
    List<SongWord> wordsOf(UUID songId);

    /** @param entryId the word's dictionary entry, or null if the dictionary doesn't have it */
    record WordPlace(UUID songId, UUID lineId, UUID entryId) {
    }

    /**
     * @param translation null if there is none
     * @param meanings    by dictionary entry, what an admin chose for the words of this line. Every other word means what the
     *                    dictionary says first
     */
    record Line(String songSlug, String songTitle, String text, String translation, Map<UUID, List<String>> meanings) {

        public List<String> meaningsOf(UUID entryId, List<String> fromDictionary) {
            return meanings.getOrDefault(entryId, fromDictionary);
        }
    }

    record Clip(Line line, String audioUrl, int startMs, int endMs, List<MarkedWord> words) {
    }

    /** From start up to, but without, end. */
    record MarkedWord(UUID entryId, int start, int end) {
    }

    /** @param partOfSpeech as the analysis saw it here: NOUN, VERB, AUX, ADJ, … */
    record SongWord(UUID entryId, UUID lineId, String partOfSpeech) {
    }
}
