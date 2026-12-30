package de.anashabib.lyricsync.learning.application.port.in.dto;

/** @param word null if nothing could be saved */
public record SaveResult(Outcome outcome, SavedWordDetails word) {

    public enum Outcome {
        SAVED,
        /** The word was saved before; now it has one more sighting. */
        LINE_ADDED,
        ALREADY_SAVED,
        /** There is no such word in the library. */
        UNKNOWN_WORD,
        /** It is in a song, but the dictionary doesn't have it, so there would be nothing to learn. */
        NOT_IN_DICTIONARY
    }

    public static SaveResult nothing(Outcome why) {
        return new SaveResult(why, null);
    }
}
