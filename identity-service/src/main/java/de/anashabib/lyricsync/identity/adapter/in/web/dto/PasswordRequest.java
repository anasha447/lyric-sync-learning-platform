package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PasswordRequest(@NotNull(message = "is missing") @Size(max = 1000, message = "is too long") String password) {

    @Override
    public String toString() {
        return "PasswordRequest[]";
    }
}
