package de.anashabib.lyricsync.statistics.application.port.out;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Reads the totals. "since" is the first day that counts. */
public interface TotalsReader {

    /** By song. A song without a listen is missing. */
    Map<UUID, Listens> listens(LocalDate today, LocalDate monthStart);

    /** Words with a meaning, over all songs, the most looked-up first. */
    List<LookedUp> words(LocalDate since, int most);

    /** Words that had no meaning when they were looked up, per song. */
    List<LookedUp> wordsWithoutMeaning(LocalDate since);

    /** By line. */
    Map<UUID, Long> replays(UUID songId, LocalDate since);

    /** The most frequent texts first. */
    List<Searched> searches(LocalDate since, int most);

    record Searched(String text, long times) {
    }

    record Listens(long today, long month, long total, long full) {
    }

    /** @param id the dictionary entry; for a word without a meaning, the song */
    record LookedUp(UUID id, String word, long times) {
    }
}
