package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;

import java.util.List;

/** @param orders what the page may offer under "Sort by" */
public record LibraryResponse(List<SongSummaryResponse> items, int page, int size, long totalItems, int totalPages,
                              List<String> orders) {

    public static LibraryResponse from(SongPage<SongSummary> songs, List<SongOrder> orders, String mediaBaseUrl) {
        SongPageResponse page = SongPageResponse.from(songs, mediaBaseUrl);
        return new LibraryResponse(page.items(), page.page(), page.size(), page.totalItems(), page.totalPages(),
                orders.stream().map(SongOrder::code).toList());
    }
}
