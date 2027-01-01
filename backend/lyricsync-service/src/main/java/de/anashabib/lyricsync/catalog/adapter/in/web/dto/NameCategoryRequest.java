package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NameCategoryRequest(
        @NotNull(message = "is required")
        @Size(max = Category.MAX_NAME_LENGTH, message = "is longer than " + Category.MAX_NAME_LENGTH + " characters")
        @Pattern(regexp = ".*[\\p{L}\\p{N}].*", message = "needs a letter or a number") String name
) {
}
