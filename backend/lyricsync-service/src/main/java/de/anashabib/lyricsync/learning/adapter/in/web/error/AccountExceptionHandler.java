package de.anashabib.lyricsync.learning.adapter.in.web.error;

import de.anashabib.lyricsync.learning.application.port.out.exception.NotAdminException;
import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.exception.AccountServiceDownException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Before the general handler, which would make a 500 of everything it doesn't know. */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AccountExceptionHandler {

    @ExceptionHandler
    ProblemDetail deleted(AccountDeletedException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "This account was deleted.");
        problem.setTitle("Not signed in");
        return problem;
    }

    @ExceptionHandler
    ProblemDetail notAdmin(NotAdminException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Your account may not do this.");
        problem.setTitle("Not allowed");
        return problem;
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> identityDown(AccountServiceDownException e) {
        log.warn("No account data: {}", e.getMessage(), e);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "We can't get the account data right now. Please try again in a few minutes.");
        problem.setTitle("Account data unavailable");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(HttpHeaders.RETRY_AFTER, "60").body(problem);
    }
}
