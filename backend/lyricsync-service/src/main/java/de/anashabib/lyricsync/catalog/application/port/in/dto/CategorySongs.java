package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;

public record CategorySongs(Category category, SongPage<SongSummary> songs) {
}
