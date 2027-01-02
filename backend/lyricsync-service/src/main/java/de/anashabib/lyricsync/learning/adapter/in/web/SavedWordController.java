package de.anashabib.lyricsync.learning.adapter.in.web;
import de.anashabib.lyricsync.learning.adapter.in.web.dto.SaveWordRequest;
import de.anashabib.lyricsync.learning.application.port.in.SavedWordsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult;
import de.anashabib.lyricsync.learning.application.port.in.dto.SavedWordDetails;
import de.anashabib.lyricsync.learning.domain.model.WordSearch;
import de.anashabib.lyricsync.learning.domain.model.enums.WordKind;
import de.anashabib.lyricsync.learning.domain.model.enums.WordOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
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
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

/** One's own saved words. The account always comes from the login token, never from the request. */
@RestController
@RequestMapping("/api/vocab")
@RequiredArgsConstructor
class SavedWordController {

    private final SavedWordsUseCase savedWords;

    /** 201 for a new word; 200 if the learner already had it, with or without this line. */
    @PostMapping
    ResponseEntity<SaveResult> save(Principal account, @Valid @RequestBody SaveWordRequest request) {
        SaveResult result = savedWords.save(idOf(account), request.tokenId());
        return switch (result.outcome()) {
            case SAVED -> ResponseEntity.status(HttpStatus.CREATED).body(result);
            case LINE_ADDED, ALREADY_SAVED -> ResponseEntity.ok(result);
            // also after a new analysis of the song: then the page is older than its words
            case UNKNOWN_WORD -> throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "This word isn't in the library any more. Please reload the song.");
            case NOT_IN_DICTIONARY -> throw withoutEntry();
        };
    }

    @GetMapping
    Page<SavedWordDetails> list(Principal account, @RequestParam(defaultValue = "") @Size(max = 80) String q,
                                @RequestParam(required = false) String kind, @RequestParam(defaultValue = "newest") String sort,
                                @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page) {
        WordSearch search = new WordSearch(q, kind == null ? null : oneOf(WordKind.values(), kind), oneOf(WordOrder.values(), sort));
        return savedWords.list(idOf(account), search, page);
    }

    /** An address says "most-heard" for MOST_HEARD. */
    private static <E extends Enum<E>> E oneOf(E[] choices, String name) {
        return Arrays.stream(choices).filter(choice -> choice.name().toLowerCase(Locale.ROOT).replace('_', '-').equals(name)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown choice '" + name + "'"));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal account, @PathVariable UUID id) {
        if (!savedWords.remove(idOf(account), id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "You have no saved word with id " + id);
        }
    }

    private static ErrorResponseException withoutEntry() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                "Our dictionary doesn't have this word yet, so it can't be saved.");
        problem.setTitle("Word without an entry");
        return new ErrorResponseException(HttpStatus.UNPROCESSABLE_CONTENT, problem, null);
    }

    private static UUID idOf(Principal account) {
        return UUID.fromString(account.getName()); // the subject of the token
    }
}
