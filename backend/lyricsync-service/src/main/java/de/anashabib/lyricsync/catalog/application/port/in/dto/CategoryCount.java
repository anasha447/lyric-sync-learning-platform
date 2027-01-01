package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.Category;

/** @param published how many of its songs learners can see */
public record CategoryCount(Category category, int songs, int published) {
}
