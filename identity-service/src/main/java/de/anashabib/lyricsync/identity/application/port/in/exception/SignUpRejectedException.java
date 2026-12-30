package de.anashabib.lyricsync.identity.application.port.in.exception;

import java.util.List;

/** The email address or the password breaks a rule. */
public class SignUpRejectedException extends RuntimeException {

    public record Problem(String field, String message) {
    }

    private final transient List<Problem> problems;

    public SignUpRejectedException(List<Problem> problems) {
        super("Sign-up rejected");
        this.problems = List.copyOf(problems);
    }

    public List<Problem> problems() {
        return problems;
    }
}
