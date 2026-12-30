package de.anashabib.lyricsync.identity.application.port.in.dto;

/** What Google says about a person, after its signature was checked. */
public record GoogleUser(String id, String email, boolean emailVerified) {

    @Override
    public String toString() {
        return "GoogleUser[]";
    }
}
