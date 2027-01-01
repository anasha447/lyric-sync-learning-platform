package de.anashabib.lyricsync.catalog.application.port.out.exception;

/** The storage is down or too slow right now. The same call can work later. */
public class MediaStorageUnavailableException extends MediaStorageException {
    public MediaStorageUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
