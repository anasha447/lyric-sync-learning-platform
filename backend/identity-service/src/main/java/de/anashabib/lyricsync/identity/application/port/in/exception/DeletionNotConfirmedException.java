package de.anashabib.lyricsync.identity.application.port.in.exception;

import java.util.List;

/** Deleting can't be undone, so an open browser isn't proof enough. */
public class DeletionNotConfirmedException extends RuntimeException {

    private final List<Way> ways;

    public DeletionNotConfirmedException(List<Way> ways) {
        super("The deletion needs a confirmation: " + ways);
        this.ways = List.copyOf(ways);
    }

    /** How this account can confirm it. */
    public List<Way> ways() {
        return ways;
    }

    public enum Way {
        PASSWORD,
        /** A new login with Google, not longer than ten minutes ago. */
        GOOGLE
    }
}
