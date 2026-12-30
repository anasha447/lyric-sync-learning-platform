package de.anashabib.lyricsync.identity.application.port.out.exception;

public class MailRefusedException extends RuntimeException {

    public MailRefusedException(String message) {
        super(message);
    }
}
