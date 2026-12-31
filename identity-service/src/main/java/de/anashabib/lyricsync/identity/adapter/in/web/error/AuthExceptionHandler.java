package de.anashabib.lyricsync.identity.adapter.in.web.error;

import de.anashabib.lyricsync.identity.adapter.in.web.AuthCookies;
import de.anashabib.lyricsync.identity.application.port.in.exception.AccessTokenOverException;
import de.anashabib.lyricsync.identity.application.port.in.exception.DeletionNotConfirmedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.EmailTakenException;
import de.anashabib.lyricsync.identity.application.port.in.exception.LinkNotValidException;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotAdminException;
import de.anashabib.lyricsync.identity.application.port.in.exception.NotSignedInException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException;
import de.anashabib.lyricsync.identity.application.port.in.exception.FormRejectedException.Problem;
import de.anashabib.lyricsync.identity.application.port.in.exception.TooManyAttemptsException;
import de.anashabib.lyricsync.identity.application.port.in.exception.WrongCredentialsException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Duration;

/** Every error in the same shape as the backend's: RFC 9457, with a list of {@code errors} where it helps. */
@RestControllerAdvice
@RequiredArgsConstructor
class AuthExceptionHandler extends ResponseEntityExceptionHandler {

    private final AuthCookies cookies;

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ex.getBody();
        problem.setTitle("Invalid request");
        problem.setDetail("Some fields are missing or invalid");
        problem.setProperty("errors", ex.getFieldErrors().stream()
                .map(e -> new Problem(e.getField(), e.getDefaultMessage())).toList());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ExceptionHandler
    ProblemDetail rejected(FormRejectedException ex) {
        ProblemDetail problem = problem(HttpStatus.UNPROCESSABLE_CONTENT, "Form rejected", "Please correct the marked fields.");
        problem.setProperty("errors", ex.problems());
        return problem;
    }

    @ExceptionHandler
    ProblemDetail emailTaken(EmailTakenException ex) {
        return problem(HttpStatus.CONFLICT, "Email already used", "This email already has an account. Log in instead.");
    }

    @ExceptionHandler
    ProblemDetail linkNotValid(LinkNotValidException ex) {
        return problem(HttpStatus.GONE, "Link not valid", ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail deletionNotConfirmed(DeletionNotConfirmedException ex) {
        boolean password = ex.ways().contains(DeletionNotConfirmedException.Way.PASSWORD);
        ProblemDetail problem = problem(HttpStatus.FORBIDDEN, "Please confirm",
                password ? "Enter your password to delete the account." : "Continue with Google again, then delete the account within 10 minutes.");
        problem.setProperty("confirmWith", ex.ways());
        return problem;
    }

    @ExceptionHandler
    ProblemDetail wrongCredentials(WrongCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Login failed", "The email or the password is wrong.");
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> tooManyAttempts(TooManyAttemptsException ex) {
        long seconds = ex.waitingTime().plus(Duration.ofMillis(999)).toSeconds(); // rounded up, never "0 seconds"
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                .body(problem(HttpStatus.TOO_MANY_REQUESTS, "Too many tries",
                        "Too many tries. Wait " + seconds + (seconds == 1 ? " second" : " seconds") + " and try again."));
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> notSignedIn(NotSignedInException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).headers(cookies.none())
                .body(problem(HttpStatus.UNAUTHORIZED, "Not signed in", "Please log in."));
    }

    /** Keeps the cookies: the refresh token may still be good. */
    @ExceptionHandler
    ProblemDetail accessTokenOver(AccessTokenOverException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Not signed in", "Please sign in first.");
    }

    @ExceptionHandler
    ProblemDetail notAdmin(NotAdminException ex) {
        return problem(HttpStatus.FORBIDDEN, "Not allowed", "Your account may not do this.");
    }

    /** No free connection, a query that took too long, or no database. All of them pass. */
    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class, QueryTimeoutException.class})
    ResponseEntity<ProblemDetail> databaseBusy(Exception ex) {
        logger.warn("The database is busy or down", ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(HttpHeaders.RETRY_AFTER, "5")
                .body(problem(HttpStatus.SERVICE_UNAVAILABLE, "Too busy", "Too many requests at the moment. Please try again in a few seconds."));
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex) {
        logger.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "Something went wrong on our side. It has been logged.");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
