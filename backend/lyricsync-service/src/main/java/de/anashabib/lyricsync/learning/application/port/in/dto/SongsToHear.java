package de.anashabib.lyricsync.learning.application.port.in.dto;

import de.anashabib.lyricsync.catalog.PublishedSongs;

/**
 * Songs to suggest after an exercise.
 *
 * @param again the song in which most rested words wait; null if none does
 * @param next  a song of the learner's level; null if the library has none
 */
public record SongsToHear(Again again, Next next) {

    public record Again(PublishedSongs.Card song, int words) {
    }

    /** @param finished true only if the learner finished every song of the level */
    public record Next(PublishedSongs.Card song, boolean finished) {
    }
}
