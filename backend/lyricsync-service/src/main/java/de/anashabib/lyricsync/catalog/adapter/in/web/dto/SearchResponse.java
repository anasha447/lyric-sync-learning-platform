package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSearchResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;

import java.util.List;

/** A page of songs like the library's, plus what the person may have meant when nothing was found. */
public record SearchResponse(List<SongSummaryResponse> items, int page, int size, long totalItems, int totalPages,
                             List<SongSummaryResponse> similar) {

    public static SearchResponse from(SongSearchResult result, String mediaBaseUrl) {
        SongPage<SongSummary> songs = result.songs();
        return new SearchResponse(cards(songs.items(), mediaBaseUrl), songs.page(), songs.size(), songs.totalItems(),
                songs.totalPages(), cards(result.similar(), mediaBaseUrl));
    }

    private static List<SongSummaryResponse> cards(List<SongSummary> songs, String mediaBaseUrl) {
        return songs.stream().map(song -> SongSummaryResponse.from(song, mediaBaseUrl)).toList();
    }
}
