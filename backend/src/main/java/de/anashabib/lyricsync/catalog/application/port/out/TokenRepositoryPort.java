package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TokenRepositoryPort {

    /** Removes the song's tokens and stores these, so analysing again never leaves old ones behind. */
    void replace(Song song, SongAnalysis analysis);

    /** All words of a song by line index, in the order they are sung. */
    Map<Integer, List<StoredToken>> findBySong(UUID songId);

    /** @param partnerId the id of the token's other half, or null */
    record StoredToken(UUID id, UUID partnerId, Token token) {
    }
}
