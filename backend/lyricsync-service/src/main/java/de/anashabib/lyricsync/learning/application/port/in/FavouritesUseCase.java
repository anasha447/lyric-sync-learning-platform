package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;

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
    Page<PublishedSongs.Card> list(UUID accountId, int page);

    /** The ids of all of them, so every heart on the site knows its state. Songs that are offline are in it too. */
    List<UUID> ids(UUID accountId);
}
