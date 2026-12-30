package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmailRequest(@NotNull(message = "is missing") @Size(max = 320, message = "is too long") String email) {
}
