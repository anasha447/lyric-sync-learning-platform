package de.anashabib.lyricsync.catalog;

import java.util.UUID;

/** Something about a published song was corrected: its title, artist, level, cover or a translation. */
public record SongCorrected(UUID songId, String slug) implements LibraryChange {
}
