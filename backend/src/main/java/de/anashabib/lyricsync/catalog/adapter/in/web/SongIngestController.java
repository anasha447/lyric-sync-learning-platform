package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.IngestSongRequest;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.error.ApiExceptionHandler;
import de.anashabib.lyricsync.catalog.application.port.in.IngestSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestSongCommand;
import jakarta.validation.Valid;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@RestController
@RequestMapping("/api/admin/songs")
@RequiredArgsConstructor
public class SongIngestController {

    private final IngestSongUseCase ingestSongUseCase;
    private final ManageSongUseCase manageSong;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> ingest(@Valid @ModelAttribute IngestSongRequest request) throws IOException {
        IngestResult result = ingestSongUseCase.ingest(toCommand(request));

        return switch (result) { // exhaustive — sealed interface, no default needed
            case IngestResult.Success success -> ResponseEntity
                    // relative, so it stays right behind Traefik and, later, HTTPS
                    .created(URI.create("/api/admin/songs/" + success.song().id()))
                    .body(SongResponse.from(success.song()));
            case IngestResult.ValidationFailure failure ->
                    ResponseEntity.of(ApiExceptionHandler.songRejected(failure.errors())).build();
        };
    }

    /** Where the song is in its analysis, and why it failed if it did. */
    @GetMapping("/{id}")
    public SongResponse get(@PathVariable UUID id) {
        return manageSong.find(id).map(SongResponse::from).orElseThrow(() -> notFound(id));
    }

    /** Sends a song that is not published for analysis (again). The result comes later, so 202. */
    @PostMapping("/{id}/analyze")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SongResponse analyze(@PathVariable UUID id) {
        return change(id, manageSong::analyze);
    }

    /** Shows the song in the library. It has to be analysed, and needs a level. */
    @PostMapping("/{id}/publish")
    public SongResponse publish(@PathVariable UUID id) {
        return change(id, manageSong::publish);
    }

    /** Takes the song out of the library. */
    @PostMapping("/{id}/unpublish")
    public SongResponse unpublish(@PathVariable UUID id) {
        return change(id, manageSong::unpublish);
    }

    // the rules in Song decide what is allowed now; a refusal is a 409 with the reason
    private static SongResponse change(UUID id, Function<UUID, Optional<Song>> step) {
        try {
            return step.apply(id).map(SongResponse::from).orElseThrow(() -> notFound(id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    private static ResponseStatusException notFound(UUID id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No song with id " + id);
    }

    private IngestSongCommand toCommand(IngestSongRequest request) throws IOException {
        byte[] lrcBytes = (request.getLrc() != null && !request.getLrc().isEmpty())
                ? request.getLrc().getBytes()
                : null;

        return new IngestSongCommand(
                request.getAudio().getBytes(), request.getAudio().getOriginalFilename(),
                lrcBytes, request.getLrcText(), request.getTitle(), request.getArtistName(),
                request.getCefrLevel(), request.getLicenseType(), request.getLicenseNote(),
                request.getDurationMs()
        );
    }
}
