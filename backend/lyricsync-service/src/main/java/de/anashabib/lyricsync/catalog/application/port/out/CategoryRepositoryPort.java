package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.Slug;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CategoryRepositoryPort {

    /** By name, with at least this many published songs. */
    List<CategoryCount> findAll(int minPublished);

    Optional<Category> findById(UUID id);

    Optional<Category> findBySlug(Slug slug);

    /** Capitals don't matter. */
    Optional<Category> findByName(String name);

    void add(Category category);

    void rename(UUID id, String name);

    void delete(UUID id);

    /** By name. */
    List<Category> findBySong(UUID songId);

    void replace(UUID songId, Set<UUID> categoryIds);

    /** The published songs of a category, the newest first. */
    SongPage<SongSummary> findSongs(UUID categoryId, int page, int size);
}
