package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
import de.anashabib.lyricsync.learning.application.port.in.dto.SongsToHear;
import de.anashabib.lyricsync.learning.adapter.in.web.dto.AnswerRequest;
import de.anashabib.lyricsync.learning.application.port.in.ReviewsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewCounts;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.UUID;

/** One's own words to review. The account always comes from the login token, never from the request. */
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
class ReviewController {

    private static final int MAX_CARDS = 100;
    private static final String SESSION = "10";
    private static final String CARDS = "cards";
    private static final String GAPS = "gaps";

    private final ReviewsUseCase reviews;

    @GetMapping("/due")
    DueReviews due(Principal account, @RequestParam(defaultValue = CARDS) String exercise, @RequestParam(defaultValue = SESSION) int limit) {
        return reviews.due(idOf(account), exercise(exercise), Math.clamp(limit, 1, MAX_CARDS));
    }

    /** For the menu, on every page: nothing is picked here. */
    @GetMapping("/count")
    ReviewCounts count(Principal account) {
        return reviews.count(idOf(account));
    }

    @PostMapping("/more")
    DueReviews more(Principal account, @RequestParam(defaultValue = CARDS) String exercise, @RequestParam(defaultValue = SESSION) int limit) {
        return reviews.more(idOf(account), exercise(exercise), Math.clamp(limit, 1, MAX_CARDS));
    }

    /** The exercise is opened again and nothing was answered: one or two new words are other ones. */
    @PostMapping("/again")
    DueReviews again(Principal account, @RequestParam(defaultValue = CARDS) String exercise, @RequestParam(defaultValue = SESSION) int limit) {
        return reviews.again(idOf(account), exercise(exercise), Math.clamp(limit, 1, MAX_CARDS));
    }

    @GetMapping("/songs")
    SongsToHear songs(Principal account) {
        return reviews.songs(idOf(account));
    }

    @PostMapping("/{id}/answer")
    ReviewResult answer(Principal account, @PathVariable UUID id, @RequestParam(defaultValue = CARDS) String exercise,
                        @Valid @RequestBody AnswerRequest request) {
        return reviews.answer(idOf(account), id, exercise(exercise), request.recall(), request.mistake())
                .orElseThrow(() -> notFound("You have no word to review with id " + id));
    }

    @DeleteMapping("/{id}/answer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void undo(Principal account, @PathVariable UUID id, @RequestParam(defaultValue = CARDS) String exercise) {
        if (!reviews.undo(idOf(account), id, exercise(exercise))) {
            throw notFound("You didn't answer a word with id " + id + " today");
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal account, @PathVariable UUID id, @RequestParam(defaultValue = CARDS) String exercise) {
        if (!reviews.remove(idOf(account), id, exercise(exercise))) {
            throw notFound("You have no word to review with id " + id);
        }
    }

    private static Exercise exercise(String name) {
        return switch (name) {
            case CARDS -> Exercise.CARD;
            case GAPS -> Exercise.GAP;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "exercise must be " + CARDS + " or " + GAPS);
        };
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private static UUID idOf(Principal account) {
        return UUID.fromString(account.getName()); // the subject of the token
    }
}
