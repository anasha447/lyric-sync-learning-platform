package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.LyricsCheckState;
import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;

import java.util.List;
import java.util.UUID;

/**
 * What the AI says about a song's lyrics.
 *
 * @param state null if they were never checked
 * @param open  how many marks nobody has decided about
 */
public record LyricsCheck(UUID songId, LyricsCheckState state, int open, List<Mark> marks) {

    /**
     * @param lines      where this text is sung; a correction changes all of them
     * @param start      the wrong words in the text; the end is exclusive
     * @param decision   null while open
     * @param correction what replaces the wrong words, or the whole line
     */
    public record Mark(UUID id, String text, List<Line> lines, int start, int end, String wrong, List<String> suggestions,
                       String reason, MarkDecision decision, String correction, boolean wholeLine) {
    }

    public record Line(int index, int startMs, int endMs) {
    }
}
