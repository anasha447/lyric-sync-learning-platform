package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.CategoriesChanged;
import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseCategoriesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageCategoriesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.application.port.in.dto.CategorySongs;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.out.CategoryRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Each change and the event that clears the old copies are saved together, or not at all. */
@Component
@RequiredArgsConstructor
public class CategoryService implements BrowseCategoriesUseCase, ManageCategoriesUseCase {

    private final CategoryRepositoryPort categories;
    private final SongRepositoryPort songs;
    private final PublishedSongQueryPort library;
    private final ApplicationEventPublisher events;

    @Override
    public List<CategoryCount> listed() {
        return categories.findAll(Category.SONGS_TO_BE_LISTED);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CategorySongs> open(Slug slug, int page) {
        return categories.findBySlug(slug).map(category ->
                new CategorySongs(category, library.findPublished(
                        new LibraryFilter(null, slug, SongOrder.LATEST), Map.of(), page, BrowseSongsUseCase.PAGE_SIZE)));
    }

    @Override
    public List<CategoryCount> all() {
        return categories.findAll(0);
    }

    // nothing to clear yet: a new category has no songs
    @Override
    @Transactional
    public Category create(String name) {
        String clean = name.strip();
        refuseTaken(clean, null);
        Category category = new Category(UUID.randomUUID(), freeSlug(clean), clean);
        categories.add(category);
        return category;
    }

    @Override
    @Transactional
    public Optional<Category> rename(UUID id, String name) {
        String clean = name.strip();
        return categories.findById(id).map(category -> {
            refuseTaken(clean, id);
            categories.rename(id, clean);
            events.publishEvent(new CategoriesChanged());
            return new Category(id, category.slug(), clean);
        });
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        categories.delete(id);
        events.publishEvent(new CategoriesChanged());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<List<Category>> ofSong(UUID songId) {
        return songs.findById(songId).map(song -> categories.findBySong(songId));
    }

    @Override
    @Transactional
    public Optional<List<Category>> assign(UUID songId, Set<UUID> categoryIds) {
        if (categoryIds.size() > Category.MAX_PER_SONG) {
            throw new IllegalArgumentException("A song can have at most " + Category.MAX_PER_SONG + " categories");
        }
        for (UUID id : categoryIds) {
            if (categories.findById(id).isEmpty()) {
                throw new IllegalArgumentException("No category with id " + id);
            }
        }
        return songs.findById(songId).map(song -> {
            categories.replace(songId, categoryIds);
            events.publishEvent(new CategoriesChanged());
            return categories.findBySong(songId);
        });
    }

    private void refuseTaken(String name, UUID allowed) {
        categories.findByName(name).filter(other -> !other.id().equals(allowed)).ifPresent(other -> {
            throw new IllegalStateException("There is already a category called \"" + other.name() + "\"");
        });
    }

    // after a rename, the old address still belongs to the renamed category
    private Slug freeSlug(String name) {
        Slug plain = Slug.fromTitle(name);
        Slug slug = plain;
        for (int number = 2; categories.findBySlug(slug).isPresent(); number++) {
            slug = plain.withNumber(number);
        }
        return slug;
    }
}
