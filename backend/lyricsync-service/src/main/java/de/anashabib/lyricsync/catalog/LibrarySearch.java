package de.anashabib.lyricsync.catalog;

/** The learners' search. Part of the catalog module's public API. */
public interface LibrarySearch {

    /** How many songs a person finds with this text now, without the suggestions for a typing mistake. */
    int songsFor(String text);
}
