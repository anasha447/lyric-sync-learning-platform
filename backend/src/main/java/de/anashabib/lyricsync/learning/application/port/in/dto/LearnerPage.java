package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** @param page counted from 0 */
public record LearnerPage(List<Item> items, int page, int size, long totalItems, int totalPages) {

    /**
     * @param displayName null until the learner gives one
     * @param level       null until the learner chooses one
     */
    public record Item(UUID id, String email, String displayName, String level, Instant joinedAt) {
    }
}
