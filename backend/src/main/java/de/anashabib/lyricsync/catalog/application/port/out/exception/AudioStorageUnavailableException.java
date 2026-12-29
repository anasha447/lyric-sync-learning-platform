package de.anashabib.lyricsync.catalog.application.port.out.exception;

/** The storage is down or too slow right now. The same call can work later. */
public class AudioStorageUnavailableException extends AudioStorageException {
    public AudioStorageUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
