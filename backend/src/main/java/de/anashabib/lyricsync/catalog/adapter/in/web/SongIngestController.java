package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.IngestSongRequest;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.error.ApiExceptionHandler;
import de.anashabib.lyricsync.catalog.application.port.in.IngestSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestSongCommand;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/songs")
public class SongIngestController {

    private final IngestSongUseCase ingestSongUseCase;
    private final ManageSongUseCase manageSong;
    private final AdminSongAnswers answers;

    public SongIngestController(IngestSongUseCase ingestSongUseCase, ManageSongUseCase manageSong,
                                @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.ingestSongUseCase = ingestSongUseCase;
        this.manageSong = manageSong;
        this.answers = new AdminSongAnswers(manageSong, mediaBaseUrl);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> ingest(@Valid @ModelAttribute IngestSongRequest request) throws IOException {
        IngestResult result = ingestSongUseCase.ingest(toCommand(request));

        return switch (result) { // exhaustive — sealed interface, no default needed
            case IngestResult.Success success -> ResponseEntity
                    // relative, so it stays right behind Traefik and, later, HTTPS
                    .created(URI.create("/api/admin/songs/" + success.song().id()))
                    .body(answers.of(success.song()));
            case IngestResult.ValidationFailure failure ->
                    ResponseEntity.of(ApiExceptionHandler.songRejected(failure.errors())).build();
        };
    }

    /** Where the song is in its analysis, and why it failed if it did. */
    @GetMapping("/{id}")
    public SongResponse get(@PathVariable UUID id) {
        return answers.of(id, () -> manageSong.find(id));
    }

    /** Sends a song that is not published for analysis (again). The result comes later, so 202. */
    @PostMapping("/{id}/analyze")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SongResponse analyze(@PathVariable UUID id) {
        return answers.of(id, () -> manageSong.analyze(id));
    }

    /** Shows the song in the library. It has to be analysed, and needs a level. */
    @PostMapping("/{id}/publish")
    public SongResponse publish(@PathVariable UUID id) {
        return answers.of(id, () -> manageSong.publish(id));
    }

    /** Takes the song out of the library. */
    @PostMapping("/{id}/unpublish")
    public SongResponse unpublish(@PathVariable UUID id) {
        return answers.of(id, () -> manageSong.unpublish(id));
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
