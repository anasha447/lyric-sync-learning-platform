package de.anashabib.lyricsync.catalog.application.port.out.exception;

/** The AI couldn't read the lyrics: not reachable, its free share is used up, or its answer makes no sense. */
public class ProofreadingException extends RuntimeException {

    public ProofreadingException(String message) {
        super(message);
    }

    public ProofreadingException(String message, Throwable cause) {
        super(message, cause);
    }
}
