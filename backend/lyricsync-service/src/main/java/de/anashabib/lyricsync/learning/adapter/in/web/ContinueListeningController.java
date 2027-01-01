package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase.Started;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/continue-listening")
@RequiredArgsConstructor
class ContinueListeningController {

    private final ContinueListeningUseCase continueListening;

    @GetMapping
    List<Started> list(Principal account) {
        return continueListening.list(idOf(account));
    }

    /** The player reports where it is: after ten seconds of playing, then on pause or when the page closes. */
    @PutMapping("/{songId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void played(Principal account, @PathVariable UUID songId, @Valid @RequestBody Position position) {
        try {
            if (!continueListening.played(idOf(account), songId, position.positionMs())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This song isn't in the library any more.");
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    @DeleteMapping("/{songId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal account, @PathVariable UUID songId) {
        continueListening.remove(idOf(account), songId);
    }

    /** "Undo". */
    @DeleteMapping("/{songId}/removal")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restore(Principal account, @PathVariable UUID songId) {
        continueListening.restore(idOf(account), songId);
    }

    record Position(@NotNull(message = "is required") Integer positionMs) {
    }

    private static UUID idOf(Principal account) {
        return UUID.fromString(account.getName()); // the subject of the token
    }
}
