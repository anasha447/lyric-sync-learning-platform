package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** What the admin does with a stored song. */
public interface ManageSongUseCase {

    Optional<Song> find(UUID id);

    /** The name of the song's artist. */
    String artistOf(Song song);

    /** Words the admin should look at, each once. Known when the analysis is done. */
    List<String> wordsWithoutMeaning(Song song);

    /**
     * Sends a song that is not published for analysis (again), with the corrections accepted in the lyrics check.
     *
     * @throws IllegalStateException if it is already being analysed, or done
     */
    Optional<Song> analyze(UUID id);

    /**
     * Shows an analysed song in the library.
     *
     * @throws IllegalStateException if it isn't ready for review, has no level, or has words without a meaning
     */
    Optional<Song> publish(UUID id);

    /**
     * Takes a song out of the library.
     *
     * @throws IllegalStateException if it isn't published
     */
    Optional<Song> unpublish(UUID id);
}
