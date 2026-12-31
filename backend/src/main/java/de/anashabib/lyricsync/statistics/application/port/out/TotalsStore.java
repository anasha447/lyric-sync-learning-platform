package de.anashabib.lyricsync.statistics.application.port.out;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Adds to the totals of a day. Reports that arrive at the same moment all count. */
public interface TotalsStore {

    void addListen(LocalDate day, UUID songId, boolean finished);

    void addLookups(LocalDate day, UUID songId, Map<Word, Integer> times);

    void addReplays(LocalDate day, UUID songId, Map<UUID, Integer> timesByLine);

    /** @param entryId null for a word without a meaning; then text is what the song says, otherwise the base form */
    record Word(UUID entryId, String text) {
    }
}
