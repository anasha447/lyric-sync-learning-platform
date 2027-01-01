package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;

public record ListedCategoryResponse(String slug, String name, int songs) {

    public static ListedCategoryResponse from(CategoryCount count) {
        return new ListedCategoryResponse(count.category().slug().value(), count.category().name(), count.published());
    }
}
