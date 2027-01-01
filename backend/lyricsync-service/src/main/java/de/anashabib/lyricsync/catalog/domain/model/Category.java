package de.anashabib.lyricsync.catalog.domain.model;

import java.util.UUID;

/**
 * A group of songs for one situation, such as "Before sleep".
 *
 * @param slug its address; it stays when the name changes
 */
public record Category(UUID id, Slug slug, String name) {

    public static final int MAX_NAME_LENGTH = 40;
    public static final int MAX_PER_SONG = 3;
    /** A category with fewer published songs isn't offered on Home, in the library or in the search. */
    public static final int SONGS_TO_BE_LISTED = 3;
}
