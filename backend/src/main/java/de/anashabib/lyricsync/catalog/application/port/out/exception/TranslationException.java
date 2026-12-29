package de.anashabib.lyricsync.catalog.application.port.out.exception;

/** Part of the translation port's contract: any adapter throws this when it can't translate. */
public class TranslationException extends RuntimeException {
    public TranslationException(String message) {
        super(message);
    }

    public TranslationException(String message, Throwable cause) {
        super(message, cause);
    }
}
