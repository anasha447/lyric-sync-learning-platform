package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport;

import java.util.UUID;

public interface ExportUseCase {

    /**
     * Everything we store about this person, in one piece.
     *
     * @param accessToken the learner's own; the identity-service answers only to that
     */
    LearnerExport export(UUID accountId, String accessToken);
}
