package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

public interface TokenRepositoryPort {

    /** Removes the song's tokens and stores these, so analysing again never leaves old ones behind. */
    void replace(Song song, SongAnalysis analysis);
}
