package de.anashabib.lyricsync.catalog.application.port.out;

/** The copies of our public answers that a CDN keeps for everybody. */
public interface SharedCachePort {

    /** Deletes all of them, or throws. */
    void clear();
}
