package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.CategorySongsResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.ListedCategoryResponse;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseCategoriesUseCase;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The categories for everybody: the same answer for every visitor. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final BrowseCategoriesUseCase categories;
    private final String mediaBaseUrl;

    public CategoryController(BrowseCategoriesUseCase categories, @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.categories = categories;
        this.mediaBaseUrl = mediaBaseUrl.replaceAll("/+$", "");
    }

    @GetMapping
    public ResponseEntity<List<ListedCategoryResponse>> list() {
        return SharedAnswer.of(categories.listed().stream().map(ListedCategoryResponse::from).toList());
    }

    @GetMapping("/{slug}")
    public ResponseEntity<CategorySongsResponse> open(@PathVariable String slug, @RequestParam(defaultValue = "0") int page) {
        SharedAnswer.checkPage(page);
        return Slug.parse(slug).flatMap(valid -> categories.open(valid, page))
                .map(opened -> SharedAnswer.of(CategorySongsResponse.from(opened, mediaBaseUrl)))
                .orElseThrow(() -> SharedAnswer.notFound("No category '" + slug + "'"));
    }
}
