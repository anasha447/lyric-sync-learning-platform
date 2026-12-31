package de.anashabib.lyricsync.statistics.adapter.in.web;

import de.anashabib.lyricsync.statistics.adapter.in.web.dto.ListenRequest;
import de.anashabib.lyricsync.statistics.application.port.in.CountListenUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Open to guests, and it never looks at who is asking. */
@RestController
@RequiredArgsConstructor
class ListenController {

    private final CountListenUseCase listens;

    @PostMapping("/api/listens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void count(@Valid @RequestBody ListenRequest request) {
        if (!listens.count(request.toReport())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No published song with id " + request.songId());
        }
    }
}
