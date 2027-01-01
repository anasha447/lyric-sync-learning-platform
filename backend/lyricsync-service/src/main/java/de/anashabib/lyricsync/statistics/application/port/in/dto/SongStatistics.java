package de.anashabib.lyricsync.statistics.application.port.in.dto;

import java.util.UUID;

/**
 * @param published false for a song that is offline now but was listened to before
 * @param fullShare how many of 100 listens reached the end, since the first day
 */
public record SongStatistics(UUID id, String slug, String title, boolean published,
                             long today, long last30Days, long total, int fullShare) {
}
