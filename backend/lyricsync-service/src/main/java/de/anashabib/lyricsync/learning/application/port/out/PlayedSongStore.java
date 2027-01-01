package de.anashabib.lyricsync.learning.application.port.out;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Which songs give words for the review. Call the changing methods only while the learner is locked. */
public interface PlayedSongStore {

    /** On the first time of a day the song can give this many words again; words saved from it before count the first time. */
    void played(UUID accountId, UUID songId, LocalDate today, int words, Instant now);

    /** Those that can still give words, the last played first. */
    List<Source> sources(UUID accountId, int most);

    void gaveWords(UUID accountId, UUID songId, int words);

    /** Every word of it is already in the review. */
    void isUsedUp(UUID accountId, UUID songId);

    /** The songs in which picked words wait to be heard again after their rest, the one with most words first. */
    List<Waiting> waiting(UUID accountId, LocalDate today);

    record Source(UUID songId, int wordsLeft) {
    }

    record Waiting(UUID songId, int words) {
    }
}
