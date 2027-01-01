package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.AdminCategoryResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.AssignCategoriesRequest;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.NameCategoryRequest;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongCategoryResponse;
import de.anashabib.lyricsync.catalog.application.port.in.ManageCategoriesUseCase;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** The admin creates categories and puts songs into them. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
class CategoryAdminController {

    private final ManageCategoriesUseCase categories;

    @GetMapping("/categories")
    List<AdminCategoryResponse> all() {
        return categories.all().stream().map(AdminCategoryResponse::from).toList();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    SongCategoryResponse create(@Valid @RequestBody NameCategoryRequest request) {
        return SongCategoryResponse.from(orConflict(() -> categories.create(request.name())));
    }

    @PutMapping("/categories/{id}")
    SongCategoryResponse rename(@PathVariable UUID id, @Valid @RequestBody NameCategoryRequest request) {
        return orConflict(() -> categories.rename(id, request.name())).map(SongCategoryResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No category with id " + id));
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        categories.delete(id);
    }

    @GetMapping("/songs/{id}/categories")
    List<SongCategoryResponse> ofSong(@PathVariable UUID id) {
        return orNotFound(id, categories.ofSong(id));
    }

    @PutMapping("/songs/{id}/categories")
    List<SongCategoryResponse> assign(@PathVariable UUID id, @Valid @RequestBody AssignCategoriesRequest request) {
        try {
            return orNotFound(id, categories.assign(id, request.categoryIds()));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    private static List<SongCategoryResponse> orNotFound(UUID songId, Optional<List<Category>> found) {
        return found.map(list -> list.stream().map(SongCategoryResponse::from).toList()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No song with id " + songId));
    }

    private static <T> T orConflict(Supplier<T> step) {
        try {
            return step.get();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }
}
