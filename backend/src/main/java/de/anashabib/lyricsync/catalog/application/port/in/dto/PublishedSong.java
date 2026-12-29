package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.util.List;
import java.util.Map;

/**
 * A published song with what it only knows by id: the artist's name, and the words of its lines.
 *
 * @param tokensByLine by line index; a line without words is missing
 */
public record PublishedSong(Song song, String artistName, Map<Integer, List<PublishedToken>> tokensByLine) {

    public PublishedSong(Song song, String artistName) {
        this(song, artistName, Map.of());
    }

    public PublishedSong withTokens(Map<Integer, List<PublishedToken>> tokens) {
        return new PublishedSong(song, artistName, tokens);
    }

    public List<PublishedToken> tokensOf(int lineIndex) {
        return tokensByLine.getOrDefault(lineIndex, List.of());
    }
}
