package de.anashabib.lyricsync.identity.application.port.in.exception;

public class EmailTakenException extends RuntimeException {

    public EmailTakenException() {
        super("The email already has an account");
    }
}
