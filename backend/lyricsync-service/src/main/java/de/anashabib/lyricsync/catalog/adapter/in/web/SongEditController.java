package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.AdminSongPageResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.CorrectSongRequest;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.TranslateLineRequest;
import de.anashabib.lyricsync.catalog.application.port.in.EditSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongOrder;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;

/** The admin's list, and every correction of a stored song. Adding and publishing are in {@link SongIngestController}. */
@RestController
@RequestMapping("/api/admin/songs")
class SongEditController {

    private static final int MAX_PAGE = 1000;
    private static final int MAX_LYRICS_CHARACTERS = 100_000; // like an upload
    private static final int MAX_NOTE = 2000;

    private final EditSongUseCase edit;
    private final AdminSongAnswers answers;

    SongEditController(EditSongUseCase edit, ManageSongUseCase manage,
                       @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.edit = edit;
        this.answers = new AdminSongAnswers(manage, mediaBaseUrl);
    }

    @GetMapping
    AdminSongPageResponse list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "newest") String sort) {
        if (page < 0 || page > MAX_PAGE) {
            throw badRequest("page must be between 0 and " + MAX_PAGE);
        }
        AdminSongOrder order = switch (sort) {
            case "newest" -> AdminSongOrder.NEWEST;
            case "title" -> AdminSongOrder.TITLE;
            default -> throw badRequest("sort must be newest or title");
        };
        return AdminSongPageResponse.from(edit.list(page, order), answers::coverUrl);
    }

    @PatchMapping("/{id}")
    SongResponse correct(@PathVariable UUID id, @Valid @RequestBody CorrectSongRequest request) {
        return answers.of(id, () -> edit.correct(id, request.toCorrection()));
    }

    /** New lyrics need a new analysis. Its result comes later, so 202. */
    @PutMapping(path = "/{id}/lyrics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    SongResponse replaceLyrics(@PathVariable UUID id, @RequestParam(required = false) MultipartFile lrc,
                               @RequestParam(required = false) String lrcText) throws IOException {
        if (lrcText != null && lrcText.length() > MAX_LYRICS_CHARACTERS) {
            throw badRequest("lrcText is longer than " + MAX_LYRICS_CHARACTERS + " characters");
        }
        byte[] file = lrc == null || lrc.isEmpty() ? null : lrc.getBytes();
        return answers.of(id, () -> edit.replaceLyrics(id, file, lrcText));
    }

    @PatchMapping("/{id}/lines/{lineId}")
    SongResponse translate(@PathVariable UUID id, @PathVariable UUID lineId, @Valid @RequestBody TranslateLineRequest request) {
        return answers.of(id, () -> edit.translate(id, lineId, request.translation()));
    }

    @PutMapping(path = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    SongResponse setCover(@PathVariable UUID id, @RequestParam MultipartFile image,
                          @RequestParam(required = false) String note) throws IOException {
        if (note != null && note.length() > MAX_NOTE) {
            throw badRequest("note is longer than " + MAX_NOTE + " characters");
        }
        byte[] bytes = image.getBytes();
        return answers.of(id, () -> edit.setCover(id, bytes, note));
    }

    @DeleteMapping("/{id}/cover")
    SongResponse removeCover(@PathVariable UUID id) {
        return answers.of(id, () -> edit.removeCover(id));
    }

    private static ResponseStatusException badRequest(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }
}
