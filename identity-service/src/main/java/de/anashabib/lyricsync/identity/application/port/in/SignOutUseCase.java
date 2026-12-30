package de.anashabib.lyricsync.identity.application.port.in;

public interface SignOutUseCase {

    /** Ends this login. An unknown token is fine: the result is the same. */
    void signOut(String refreshToken);

    /** Ends every login of the account this token belongs to. */
    void signOutEverywhere(String refreshToken);
}
