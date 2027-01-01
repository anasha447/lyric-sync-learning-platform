package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;

import java.util.UUID;

/** A category without its numbers, for the admin. */
public record SongCategoryResponse(UUID id, String slug, String name) {

    public static SongCategoryResponse from(Category category) {
        return new SongCategoryResponse(category.id(), category.slug().value(), category.name());
    }
}
