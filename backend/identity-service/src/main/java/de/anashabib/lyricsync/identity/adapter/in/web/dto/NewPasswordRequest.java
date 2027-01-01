package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import de.anashabib.lyricsync.identity.application.port.in.dto.NewPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param keepSignedIn the box in the form; ticked if it isn't sent */
public record NewPasswordRequest(
        @NotNull(message = "is missing") @Size(max = 200, message = "is too long")
        @Schema(description = "What comes after #token= in the link") String token,
        @NotNull(message = "is missing") @Size(max = 1000, message = "is too long") String password,
        Boolean keepSignedIn) {

    public NewPassword toNewPassword() {
        return new NewPassword(token, password, keepSignedIn == null || keepSignedIn);
    }

    @Override
    public String toString() {
        return "NewPasswordRequest[]";
    }
}
