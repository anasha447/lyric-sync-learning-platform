package de.anashabib.lyricsync.learning.application.port.out;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What a learner did on which of their days. All periods include both ends. */
public interface ActivityStore {

    void addSongDay(UUID accountId, LocalDate day);

    Set<LocalDate> songDays(UUID accountId, LocalDate start, LocalDate end);

    /** A word practised in two exercises counts once a day. Days without a review are missing. */
    Map<LocalDate, Integer> reviewedWords(UUID accountId, LocalDate start, LocalDate end);

    /** Each word once, by its last answer in this time. */
    Answers answers(UUID accountId, LocalDate start, LocalDate end);

    /** Learned in one of the exercises; a word learned in both counts once. */
    int learnedWords(UUID accountId);

    record Answers(int known, int notYet) {
    }
}
