package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.Progress;

import java.util.UUID;

public interface ProgressUseCase {

    /** How far the learner is in the library as it is now. A completed song that was taken offline counts again when it returns. */
    Progress get(UUID accountId);
}
