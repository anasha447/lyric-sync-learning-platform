package de.anashabib.lyricsync.learning.domain.model;

/** A value a learner can't have, with the field it was meant for. */
public class InvalidLearnerException extends RuntimeException {

    private final String field;

    public InvalidLearnerException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
