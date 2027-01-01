package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.DecideMarkRequest;
import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LyricsCheck;
import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Lines the AI marked in the lyrics. "Continue" is the song's analysis: {@link SongIngestController#analyze}. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
class LyricsCheckController {

    private final CheckLyricsUseCase lyrics;

    @GetMapping("/songs/{id}/lyrics-check")
    LyricsCheck check(@PathVariable UUID id) {
        return found(() -> lyrics.check(id), "song", id);
    }

    /** Checks (again). The result comes later, so 202. */
    @PostMapping("/songs/{id}/lyrics-check")
    @ResponseStatus(HttpStatus.ACCEPTED)
    LyricsCheck start(@PathVariable UUID id) {
        return found(() -> lyrics.start(id), "song", id);
    }

    @PutMapping("/lyrics-marks/{id}/decision")
    LyricsCheck decide(@PathVariable UUID id, @Valid @RequestBody DecideMarkRequest request) {
        return found(() -> request.decision() == MarkDecision.IGNORED ? lyrics.ignore(id)
                : lyrics.accept(id, request.correction(), Boolean.TRUE.equals(request.wholeLine())), "mark", id);
    }

    @DeleteMapping("/lyrics-marks/{id}/decision")
    LyricsCheck reopen(@PathVariable UUID id) {
        return found(() -> lyrics.reopen(id), "mark", id);
    }

    private static LyricsCheck found(Supplier<Optional<LyricsCheck>> action, String what, UUID id) {
        try {
            return action.get().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No " + what + " with id " + id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }
}
