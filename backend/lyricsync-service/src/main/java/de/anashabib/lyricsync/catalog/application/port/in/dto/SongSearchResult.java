package de.anashabib.lyricsync.catalog.application.port.in.dto;

import java.util.List;

/** @param similar what the person may have meant; only filled when nothing was found */
public record SongSearchResult(SongPage<SongSummary> songs, List<SongSummary> similar) {
    public SongSearchResult {
        similar = List.copyOf(similar);
    }
}
