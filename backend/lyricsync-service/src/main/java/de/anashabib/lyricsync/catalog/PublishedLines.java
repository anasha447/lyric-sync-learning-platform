package de.anashabib.lyricsync.catalog;

import de.anashabib.lyricsync.catalog.domain.FittingMeanings;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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

    /**
     * Random words from the whole library, each in one of its lines.
     *
     * @param level         songs of this level come first; null if none does
     * @param partsOfSpeech as in {@link SongWord}
     * @param without       entries that aren't wanted
     */
    List<WordPlace> randomWords(String level, Set<String> partsOfSpeech, Set<UUID> without, int most);

    /** Those of the given tokens that are words of this song, if learners can see it. */
    Map<UUID, SungWord> wordsIn(UUID songId, Collection<UUID> tokenIds);

    /** Those of the given ids that are lines of this song, if learners can see it. */
    Set<UUID> linesIn(UUID songId, Collection<UUID> lineIds);

    /** @param text the base form; for a word without an entry, what the song says */
    record SungWord(UUID entryId, String text) {
    }

    /** @param entryId the word's dictionary entry, or null if the dictionary doesn't have it */
    record WordPlace(UUID songId, UUID lineId, UUID entryId) {
    }

    /**
     * @param translation null if there is none
     * @param meanings    by dictionary entry, what an admin chose for the words of this line. For every other word the
     *                    translation decides
     */
    record Line(String songSlug, String songTitle, String text, String translation, Map<UUID, List<String>> meanings) {

        /** What a learner reads about a word of this line: up to three out of all its meanings, the fitting one first. */
        public List<String> meaningsOf(UUID entryId, List<String> all) {
            List<String> chosen = meanings.get(entryId);
            return FittingMeanings.shorten(chosen == null ? FittingMeanings.choose(all, translation) : chosen);
        }
    }

    record Clip(Line line, String audioUrl, int startMs, int endMs, List<MarkedWord> words) {

        /** Two places for a separable verb, or for a word the line repeats; none if a new analysis lost it. */
        public List<MarkedWord> placesOf(UUID entryId) {
            return words.stream().filter(word -> word.entryId().equals(entryId)).toList();
        }
    }

    /**
     * From start up to, but without, end.
     *
     * @param article the form of "der" that belongs to a noun, also with adjectives in between: "der" in "der stillen Nacht"
     */
    record MarkedWord(UUID entryId, int start, int end, Article article) {
    }

    record Article(int start, int end) {
    }

    /** @param partOfSpeech as the analysis saw it here: NOUN, VERB, AUX, ADJ, … */
    record SongWord(UUID entryId, UUID lineId, String partOfSpeech) {
    }

    /** The same for a word whose line can't be shown any more. */
    static List<String> meaningsWithoutLine(List<String> all) {
        return FittingMeanings.shorten(FittingMeanings.choose(all, null));
    }
}
