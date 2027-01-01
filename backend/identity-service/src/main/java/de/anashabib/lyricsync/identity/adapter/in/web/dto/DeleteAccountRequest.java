package de.anashabib.lyricsync.identity.adapter.in.web.dto;

import jakarta.validation.constraints.Size;

/** @param password missing if the learner has just signed in with Google again */
public record DeleteAccountRequest(@Size(max = 1000, message = "is too long") String password) {

    @Override
    public String toString() {
        return "DeleteAccountRequest[]";
    }
}
