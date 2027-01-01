package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.catalog.SongLibrary;
import de.anashabib.lyricsync.learning.application.port.in.dto.Progress;

import java.util.UUID;

public interface ProgressUseCase {

    /** How far the learner is in the library as it is now. A completed song that was taken offline counts again when it returns. */
    Progress get(UUID accountId);

    /**
     * The library without the songs this learner has completed.
     *
     * @throws IllegalArgumentException if the level, category, order or page isn't valid
     */
    SongLibrary.Page notCompleted(UUID accountId, String level, String category, String order, int page);
}
