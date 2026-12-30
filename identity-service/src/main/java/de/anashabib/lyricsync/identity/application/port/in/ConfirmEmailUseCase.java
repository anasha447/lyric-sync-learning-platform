package de.anashabib.lyricsync.identity.application.port.in;

public interface ConfirmEmailUseCase {

    /** @param token from the link in the mail */
    void confirm(String token);

    /** One more mail, for a signed-in learner who can't find the first one. */
    void sendAgain(String refreshToken);
}
