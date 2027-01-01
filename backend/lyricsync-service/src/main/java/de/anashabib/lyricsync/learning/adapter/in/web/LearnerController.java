package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.adapter.in.web.dto.LearnerRequest;
import de.anashabib.lyricsync.learning.adapter.in.web.dto.LearnerResponse;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.domain.model.InvalidLearnerException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One's own learner. The account always comes from the login token, never from the request, so nobody reaches another one. */
@RestController
@RequiredArgsConstructor
class LearnerController {

    private final LearnerUseCase learners;

    @GetMapping("/api/me/learner")
    LearnerResponse get(Principal account) {
        return LearnerResponse.from(learners.get(idOf(account)));
    }

    @PatchMapping("/api/me/learner")
    LearnerResponse change(Principal account, @RequestBody LearnerRequest request) {
        return LearnerResponse.from(learners.change(idOf(account), request.toChange()));
    }

    /** What the browser kept while there was no account. Works once; later calls change nothing. */
    @PostMapping("/api/me/guest-import")
    LearnerResponse importGuest(Principal account, @RequestBody LearnerRequest request) {
        return LearnerResponse.from(learners.importGuest(idOf(account), request.toChange(), request.songs(), request.started()));
    }

    /** The learner played a song to its end. */
    @PostMapping("/api/progress/songs/{id}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void complete(Principal account, @PathVariable UUID id) {
        if (!learners.completeSong(idOf(account), id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No published song with id " + id);
        }
    }

    @ExceptionHandler
    ProblemDetail invalid(InvalidLearnerException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.field() + " " + e.getMessage());
        problem.setTitle("Invalid learner");
        problem.setProperty("errors", List.of(Map.of("field", e.field(), "message", e.getMessage())));
        return problem;
    }

    private static UUID idOf(Principal account) {
        return UUID.fromString(account.getName()); // the subject of the token
    }
}
