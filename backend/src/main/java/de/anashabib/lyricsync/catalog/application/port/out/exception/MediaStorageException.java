package de.anashabib.lyricsync.catalog.application.port.out.exception;

/** Part of the storage port's contract: any adapter throws this when it can't store or delete audio. */
public class MediaStorageException extends RuntimeException {
    public MediaStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}