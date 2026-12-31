package de.anashabib.lyricsync.statistics.application.port.in;

import de.anashabib.lyricsync.statistics.application.port.in.dto.ListenReport;

public interface CountListenUseCase {

    /**
     * Adds a listen to today's totals. Words and lines that don't belong to the song are left out: after a new
     * analysis, a browser can still have the old ones.
     *
     * @return false if learners can't see this song
     */
    boolean count(ListenReport report);
}
