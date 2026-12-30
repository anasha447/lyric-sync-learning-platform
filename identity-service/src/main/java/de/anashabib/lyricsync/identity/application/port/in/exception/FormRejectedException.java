package de.anashabib.lyricsync.identity.application.port.in.exception;

import java.util.List;

/** The email address or the password breaks a rule. */
public class FormRejectedException extends RuntimeException {

    public record Problem(String field, String message) {
    }

    private final transient List<Problem> problems;

    public FormRejectedException(List<Problem> problems) {
        super("Form rejected");
        this.problems = List.copyOf(problems);
    }

    public List<Problem> problems() {
        return problems;
    }
}
