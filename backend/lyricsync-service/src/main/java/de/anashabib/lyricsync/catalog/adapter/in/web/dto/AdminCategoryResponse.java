package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.domain.model.Category;

import java.util.UUID;

/** @param listed whether learners find it on Home, in the library and in the search */
public record AdminCategoryResponse(UUID id, String slug, String name, int songs, int published, boolean listed) {

    public static AdminCategoryResponse from(CategoryCount count) {
        Category category = count.category();
        return new AdminCategoryResponse(category.id(), category.slug().value(), category.name(), count.songs(),
                count.published(), count.published() >= Category.SONGS_TO_BE_LISTED);
    }
}
