package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongResponse;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** The same answers for everything an admin does with a song. */
class AdminSongAnswers {

    private final ManageSongUseCase songs;
    private final String mediaBaseUrl;

    AdminSongAnswers(ManageSongUseCase songs, String mediaBaseUrl) {
        this.songs = songs;
        this.mediaBaseUrl = mediaBaseUrl.replaceAll("/+$", "");
    }

    SongResponse of(Song song) {
        return SongResponse.from(song, songs.artistOf(song), songs.wordsWithoutMeaning(song), mediaBaseUrl);
    }

    /** The rules in Song decide what is allowed now; a refusal is a 409 with the reason. */
    SongResponse of(UUID id, Supplier<Optional<Song>> step) {
        try {
            return step.get().map(this::of).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "No song with id " + id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    String coverUrl(String coverKey) {
        return coverKey == null ? null : mediaBaseUrl + "/" + coverKey;
    }
}
