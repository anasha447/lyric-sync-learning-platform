package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.domain.model.Category;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The admin's side of the categories. */
public interface ManageCategoriesUseCase {

    /** Every category, by name. */
    List<CategoryCount> all();

    /** @throws IllegalStateException if another category has this name */
    Category create(String name);

    /**
     * Changes the name; the address stays.
     *
     * @throws IllegalStateException if another category has this name
     */
    Optional<Category> rename(UUID id, String name);

    /** Its songs stay. Deleting one that doesn't exist changes nothing. */
    void delete(UUID id);

    /** Empty if there is no such song. */
    Optional<List<Category>> ofSong(UUID songId);

    /**
     * Puts a song into exactly these categories.
     *
     * @return empty if there is no such song
     * @throws IllegalArgumentException if there are too many, or one of them doesn't exist
     */
    Optional<List<Category>> assign(UUID songId, Set<UUID> categoryIds);
}
