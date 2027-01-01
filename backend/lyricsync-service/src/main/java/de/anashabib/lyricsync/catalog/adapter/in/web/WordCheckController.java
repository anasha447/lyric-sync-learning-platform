package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.CorrectWordRequest;
import de.anashabib.lyricsync.catalog.application.port.in.CheckWordsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongWords;
import de.anashabib.lyricsync.catalog.domain.model.enums.MatchStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/** The admin's word list of a song, and the dictionary behind it. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
class WordCheckController {

    private final CheckWordsUseCase check;

    /** Without a status all words: a word can also be linked to the wrong entry. */
    @GetMapping("/songs/{id}/tokens")
    SongWords words(@PathVariable UUID id, @RequestParam(required = false) MatchStatus status) {
        SongWords song = check.words(id).orElseThrow(() -> notFound("song", id));
        return status == null ? song : new SongWords(song.songId(), song.lines().stream()
                .map(line -> new SongWords.Line(line.id(), line.index(), line.text(), line.translation(),
                        line.words().stream().filter(word -> word.status().equals(status.name())).toList()))
                .filter(line -> !line.words().isEmpty())
                .toList());
    }

    @GetMapping("/dictionary")
    List<EntryChoice> search(@RequestParam String word) {
        return check.search(word);
    }

    @PatchMapping("/tokens/{id}")
    SongWords correct(@PathVariable UUID id, @Valid @RequestBody CorrectWordRequest request) {
        try {
            return check.correct(id, request.toCorrection()).orElseThrow(() -> notFound("word", id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    private static ResponseStatusException notFound(String what, UUID id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No " + what + " with id " + id);
    }
}
