package de.anashabib.lyricsync.identity.application.port.in.exception;

/** A link from a mail that is used, too old or wrong. The message is for the learner. */
public class LinkNotValidException extends RuntimeException {

    public LinkNotValidException(String message) {
        super(message);
    }
}
