package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.application.port.in.dto.CategorySongs;
import de.anashabib.lyricsync.catalog.domain.model.Slug;

import java.util.List;
import java.util.Optional;

/** The categories as learners and guests see them. */
public interface BrowseCategoriesUseCase {

    /** Only those with enough songs, by name. */
    List<CategoryCount> listed();

    /** One category with its published songs, the newest first, however few there are. */
    Optional<CategorySongs> open(Slug slug, int page);
}
