package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TranslateLineRequest(
        @NotBlank(message = "is required") @Size(max = 1000, message = "is longer than 1000 characters") String translation
) {
}
