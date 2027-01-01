package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategorySongs;

/** One category with a page of its songs. */
public record CategorySongsResponse(String slug, String name, SongPageResponse songs) {

    public static CategorySongsResponse from(CategorySongs opened, String mediaBaseUrl) {
        return new CategorySongsResponse(opened.category().slug().value(), opened.category().name(),
                SongPageResponse.from(opened.songs(), mediaBaseUrl));
    }
}
