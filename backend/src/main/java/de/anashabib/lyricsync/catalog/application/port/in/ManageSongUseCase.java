package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.util.Optional;
import java.util.UUID;

/** What the admin does with a stored song. */
public interface ManageSongUseCase {

    Optional<Song> find(UUID id);

    /**
     * Sends a song that is not published for analysis (again).
     *
     * @throws IllegalStateException if it is already being analysed, or done
     */
    Optional<Song> analyze(UUID id);
}
