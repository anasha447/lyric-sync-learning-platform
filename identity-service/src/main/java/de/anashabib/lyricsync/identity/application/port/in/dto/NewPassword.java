package de.anashabib.lyricsync.identity.application.port.in.dto;

/** @param token from the link in the mail */
public record NewPassword(String token, String password, boolean keepSignedIn) {

    /** Without the secrets, so that they can't end up in a log. */
    @Override
    public String toString() {
        return "NewPassword[]";
    }
}
