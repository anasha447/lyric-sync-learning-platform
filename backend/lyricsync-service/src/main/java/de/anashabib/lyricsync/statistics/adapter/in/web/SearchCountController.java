package de.anashabib.lyricsync.statistics.adapter.in.web;

import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Open to guests, and it never looks at who is asking. Apart from the search itself: Cloudflare answers many
 * searches without us, and the page already asks while a person is still typing.
 */
@RestController
@RequiredArgsConstructor
class SearchCountController {

    private final CountSearchUseCase searches;

    @PostMapping("/api/searches")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void count(@Valid @RequestBody Searched searched) {
        searches.count(searched.text());
    }

    record Searched(@NotBlank(message = "is required") @Size(max = 80, message = "has more than 80 characters") String text) {
    }
}
