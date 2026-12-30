package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import de.anashabib.lyricsync.identity.application.port.in.dto.Credentials;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param keepSignedIn the box in the form; ticked if it isn't sent */
public record CredentialsRequest(
        @NotNull(message = "is missing") @Size(max = 320, message = "is too long") String email,
        @NotNull(message = "is missing") @Size(max = 1000, message = "is too long") String password,
        Boolean keepSignedIn) {

    public Credentials toCredentials() {
        return new Credentials(email, password, keepSignedIn == null || keepSignedIn);
    }

    @Override
    public String toString() {
        return "CredentialsRequest[email=" + email + "]";
    }
}
