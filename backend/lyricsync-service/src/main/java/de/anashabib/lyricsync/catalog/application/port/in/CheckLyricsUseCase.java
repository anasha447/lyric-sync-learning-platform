package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.LyricsCheck;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * An AI marks lines that may be misheard; the admin listens and decides about each mark. The corrections are put
 * into the lyrics together, when the song is analysed: {@link ManageSongUseCase#analyze}.
 * An empty result means that there is no such song or mark.
 */
public interface CheckLyricsUseCase {

    Optional<LyricsCheck> check(UUID songId);

    /** @throws IllegalStateException if the AI isn't set up, a check is under way, or the song can't be changed now */
    Optional<LyricsCheck> start(UUID songId);

    /**
     * @param correction what is really sung
     * @param wholeLine  the correction is the whole line, for a mistake next to the marked words
     * @throws IllegalStateException while the song is published or being analysed
     */
    Optional<LyricsCheck> accept(UUID markId, String correction, boolean wholeLine);

    Optional<LyricsCheck> ignore(UUID markId);

    Optional<LyricsCheck> reopen(UUID markId);

    void giveUpOnChecksStartedBefore(Instant limit);
}
