package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotNull(message = "is missing") @Size(max = 1000, message = "is too long") String currentPassword,
        @NotNull(message = "is missing") @Size(max = 1000, message = "is too long") String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
