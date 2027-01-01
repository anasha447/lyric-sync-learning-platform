package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;

/** A category as learners see it: where its page is, and its name. */
public record CategoryResponse(String slug, String name) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.slug().value(), category.name());
    }
}
