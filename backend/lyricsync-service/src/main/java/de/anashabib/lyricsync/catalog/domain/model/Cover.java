package de.anashabib.lyricsync.catalog.domain.model;

/** @param note where the picture comes from, or null */
public record Cover(CoverKey key, String note) {
    public Cover {
        if (key == null) {
            throw new IllegalArgumentException("A cover needs a file");
        }
        note = note == null || note.isBlank() ? null : note.strip();
    }
}
