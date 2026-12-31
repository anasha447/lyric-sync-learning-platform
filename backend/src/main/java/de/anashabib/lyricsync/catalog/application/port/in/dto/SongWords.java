package de.anashabib.lyricsync.catalog.application.port.in.dto;

import java.util.List;
import java.util.UUID;

/** All words of a song, for checking them. Lines without words are left out. */
public record SongWords(UUID songId, List<Line> lines) {

    public record Line(UUID id, int index, String text, String translation, List<Word> words) {
    }

    /**
     * @param start     where the word starts in the line's text; the end is exclusive
     * @param status    UNMATCHED needs an admin, IGNORED needs no meaning, MATCHED has an entry
     * @param corrected an admin decided this, and a new analysis keeps it
     * @param partnerId the other half of a split verb, or null. Both halves are corrected together
     * @param meanings  what a learner sees, here with the long notes
     */
    public record Word(UUID id, String text, int start, int end, String lemma, String partOfSpeech, String status,
                       boolean corrected, UUID partnerId, UUID entryId, List<String> meanings) {
    }
}
