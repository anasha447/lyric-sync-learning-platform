package de.anashabib.lyricsync.catalog.domain.validation;

import java.util.List;

/** A change that would make the song invalid, with everything that is wrong. Nothing was saved. */
public class SongRejectedException extends RuntimeException {

    private final transient List<ValidationError> errors;

    public SongRejectedException(List<ValidationError> errors) {
        super(errors.toString());
        this.errors = List.copyOf(errors);
    }

    public List<ValidationError> errors() {
        return errors;
    }
}
