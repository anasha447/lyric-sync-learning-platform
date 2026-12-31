package de.anashabib.lyricsync.catalog.domain.model.enums;

/** Where the AI's check of a song's lyrics is. */
public enum LyricsCheckState {
    WAITING,
    RUNNING,
    DONE,
    /** The AI gave no usable answer. The admin repeats the check or goes on without it. */
    UNAVAILABLE;

    public boolean isUnderWay() {
        return this == WAITING || this == RUNNING;
    }
}
