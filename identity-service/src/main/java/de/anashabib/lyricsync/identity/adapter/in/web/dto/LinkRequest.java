package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LinkRequest(
        @NotNull(message = "is missing") @Size(max = 200, message = "is too long")
        @Schema(description = "What comes after #token= in the link") String token) {

    @Override
    public String toString() {
        return "LinkRequest[]";
    }
}
