package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.DecideCaseRequest;
import de.anashabib.lyricsync.catalog.application.port.in.CheckCasesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCases;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Akkusativ and Dativ in a song's lines, for the admin to confirm. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
class CaseCheckController {

    private final CheckCasesUseCase check;

    @GetMapping("/songs/{id}/cases")
    SongCases cases(@PathVariable UUID id) {
        return found(() -> check.cases(id), "song", id);
    }

    @PostMapping("/songs/{id}/cases/confirm")
    SongCases confirmAll(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean unchecked) {
        return found(() -> check.confirmAll(id, unchecked), "song", id);
    }

    @PutMapping("/cases/{id}/decision")
    SongCases decide(@PathVariable UUID id, @Valid @RequestBody DecideCaseRequest request) {
        return found(() -> check.decide(id, request.decision()), "case", id);
    }

    private static SongCases found(Supplier<Optional<SongCases>> action, String what, UUID id) {
        try {
            return action.get().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No " + what + " with id " + id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }
}
