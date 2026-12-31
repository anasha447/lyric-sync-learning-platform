package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.application.port.in.LearnerListUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerDetails;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerPage;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerTotals;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/learners")
@RequiredArgsConstructor
class LearnerListController {

    private static final String TOKEN = "access_token";

    private final LearnerListUseCase learners;

    @GetMapping
    LearnerPage page(@CookieValue(TOKEN) String token, @RequestParam(defaultValue = "") @Size(max = 254) String email,
                     @RequestParam(defaultValue = "0") @Min(0) int page) {
        return learners.page(token, email, page);
    }

    @GetMapping("/totals")
    LearnerTotals totals(@CookieValue(TOKEN) String token) {
        return learners.totals(token);
    }

    @GetMapping("/{id}")
    LearnerDetails one(@CookieValue(TOKEN) String token, @PathVariable UUID id) {
        return learners.find(token, id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no such account."));
    }
}
