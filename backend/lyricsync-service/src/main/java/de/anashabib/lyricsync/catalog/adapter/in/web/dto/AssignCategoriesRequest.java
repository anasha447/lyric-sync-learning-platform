package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record AssignCategoriesRequest(
        @NotNull(message = "is required") Set<@NotNull(message = "is empty") UUID> categoryIds
) {
}
