package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.catalog.PublishedSongs;

import java.util.List;
import java.util.UUID;

/** Songs a learner marked to find them again. */
public interface FavouritesUseCase {

    /**
     * Doing it twice changes nothing.
     *
     * @return false if the library doesn't have this song
     */
    boolean add(UUID accountId, UUID songId);

    void remove(UUID accountId, UUID songId);

    /** The newest first. A song that was taken offline is left out until it returns. */
    List<PublishedSongs.Card> list(UUID accountId);
}
