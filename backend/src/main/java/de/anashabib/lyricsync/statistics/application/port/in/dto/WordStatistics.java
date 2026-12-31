package de.anashabib.lyricsync.statistics.application.port.in.dto;

import java.util.List;
import java.util.UUID;

/**
 * @param words          the most looked-up words that have a meaning
 * @param withoutMeaning the most looked-up ones that still have none, so the admin knows where to begin
 */
public record WordStatistics(List<Word> words, List<MissingWord> withoutMeaning) {

    public record Word(UUID entryId, String word, long times) {
    }

    public record MissingWord(String word, long times, List<Song> songs) {
    }

    public record Song(UUID id, String title) {
    }
}
