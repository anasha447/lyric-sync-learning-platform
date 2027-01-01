package de.anashabib.lyricsync.statistics.application.port.in.dto;

import java.util.List;

/**
 * @param searches     what people search for most
 * @param withoutSongs the most frequent ones that find nothing now, so the admin knows which songs are missing
 */
public record SearchStatistics(List<Search> searches, List<Search> withoutSongs) {

    /** @param songs how many songs this text finds now */
    public record Search(String text, long times, int songs) {
    }
}
