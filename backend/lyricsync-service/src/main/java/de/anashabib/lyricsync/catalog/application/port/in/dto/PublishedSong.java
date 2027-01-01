package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.util.List;
import java.util.Map;

/**
 * A published song with what it only knows by id: the artist's name, and the words of its lines.
 *
 * @param tokensByLine by line index; a line without words is missing
 * @param casesByLine  confirmed Akkusativ and Dativ, by line index
 */
public record PublishedSong(Song song, String artistName, Map<Integer, List<PublishedToken>> tokensByLine,
                            Map<Integer, List<PublishedCase>> casesByLine, List<Category> categories) {

    public PublishedSong(Song song, String artistName) {
        this(song, artistName, Map.of());
    }

    public PublishedSong(Song song, String artistName, Map<Integer, List<PublishedToken>> tokensByLine) {
        this(song, artistName, tokensByLine, Map.of(), List.of());
    }

    public PublishedSong with(Map<Integer, List<PublishedToken>> tokens, Map<Integer, List<PublishedCase>> cases,
                              List<Category> categories) {
        return new PublishedSong(song, artistName, tokens, cases, categories);
    }

    public List<PublishedCase> casesOf(int lineIndex) {
        return casesByLine.getOrDefault(lineIndex, List.of());
    }

    public List<PublishedToken> tokensOf(int lineIndex) {
        return tokensByLine.getOrDefault(lineIndex, List.of());
    }
}
