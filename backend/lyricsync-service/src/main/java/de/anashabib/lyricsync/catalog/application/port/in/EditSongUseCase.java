package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongSummary;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCorrection;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.util.Optional;
import java.util.UUID;

/**
 * Everything an admin can correct about a stored song. Its address stays the same, whatever changes.
 * An empty result means that there is no such song or line. A value a song can't have throws a
 * {@link de.anashabib.lyricsync.catalog.domain.validation.SongRejectedException}.
 */
public interface EditSongUseCase {

    /** All songs, whatever their status, the newest first. */
    SongPage<AdminSongSummary> list(int page, AdminSongOrder order);

    /** Another spelling of the same artist's name corrects it on all of their songs. */
    Optional<Song> correct(UUID id, SongCorrection correction);

    /**
     * Replaces the lyrics and their times, and analyses the song again. A line whose text stays keeps its translation.
     *
     * @param lrcFile the file, or null for pasted text
     * @throws IllegalStateException while the song is published or being analysed
     */
    Optional<Song> replaceLyrics(UUID id, byte[] lrcFile, String lrcText);

    /** @throws IllegalStateException for a line without text */
    Optional<Song> translate(UUID id, UUID lineId, String translation);

    /** @param note where the picture comes from, or null */
    Optional<Song> setCover(UUID id, byte[] image, String note);

    /** The song uses generated artwork again. */
    Optional<Song> removeCover(UUID id);
}
