package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * @param levels         all of them, the easiest first
 * @param completedSongs only songs that learners can see right now
 */
public record Progress(List<Level> levels, Set<UUID> completedSongs) {

    /** "4 / 12 songs completed" */
    public record Level(String level, int completed, int published) {
    }
}
