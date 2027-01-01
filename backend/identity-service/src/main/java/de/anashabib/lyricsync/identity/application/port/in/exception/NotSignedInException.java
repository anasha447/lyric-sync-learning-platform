package de.anashabib.lyricsync.identity.application.port.in.exception;

/** No login belongs to this token: it is over, was ended, or never existed. */
public class NotSignedInException extends RuntimeException {

    public NotSignedInException() {
        super("Not signed in");
    }
}
