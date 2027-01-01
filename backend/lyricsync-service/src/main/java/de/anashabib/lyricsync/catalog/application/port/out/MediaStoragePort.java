package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.MediaKey;

/** Where the audio and the covers live. */
public interface MediaStoragePort {
    /**
     * Stores a file under its key. Storing the same key again is harmless: same key, same bytes.
     *
     * @return true if this call wrote the file, false if it was already there
     */
    boolean store(MediaKey key, byte[] content);

    /** Removes the file; nothing happens if it isn't there. */
    void delete(MediaKey key);
}
