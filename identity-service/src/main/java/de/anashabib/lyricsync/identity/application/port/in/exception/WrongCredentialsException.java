package de.anashabib.lyricsync.identity.application.port.in.exception;

/** The email or the password is wrong. Which one, we never say. */
public class WrongCredentialsException extends RuntimeException {

    public WrongCredentialsException() {
        super("Wrong email or password");
    }
}
