package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

import java.util.UUID;

/**
 * What came of a song's analysis. Messages can arrive twice or late, so a song that isn't
 * being analysed (any more) stays as it is.
 */
public interface RecordAnalysisUseCase {

    void succeeded(SongAnalysis analysis);

    /** @param reason shown to the admin */
    void failed(UUID songId, String reason);
}
