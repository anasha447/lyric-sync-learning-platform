package de.anashabib.lyricsync.identity.application.port.in.dto;

/** What somebody types into the sign-up or login form. */
public record Credentials(String email, String password, boolean keepSignedIn) {

    /** Without the password, so that it can't end up in a log. */
    @Override
    public String toString() {
        return "Credentials[email=" + email + "]";
    }
}
