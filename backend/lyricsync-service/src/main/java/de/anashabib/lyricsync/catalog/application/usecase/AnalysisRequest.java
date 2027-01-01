package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongIngested;
import de.anashabib.lyricsync.catalog.domain.model.Song;

/** Builds the message that asks for a song's analysis: after an upload, and when an admin asks again. */
final class AnalysisRequest {

    private AnalysisRequest() {
    }

    static SongIngested of(Song song) {
        return new SongIngested(song.id(), song.run().id(), song.lines().stream()
                .filter(line -> !line.instrumental())
                .map(line -> new SongIngested.Line(line.lineIndex(), line.rawText()))
                .toList());
    }
}
