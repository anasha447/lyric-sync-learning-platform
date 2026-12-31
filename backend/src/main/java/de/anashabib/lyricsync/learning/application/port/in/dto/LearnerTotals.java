package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.util.Map;

/**
 * @param perLevel  every level, also with 0
 * @param perReason every reason, also with 0; learners with several reasons count for each
 */
public record LearnerTotals(long total, long newThisMonth, Map<String, Integer> perLevel, Map<String, Integer> perReason) {
}
