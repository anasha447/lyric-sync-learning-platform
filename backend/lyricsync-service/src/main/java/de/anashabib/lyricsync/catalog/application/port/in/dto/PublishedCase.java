package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;

/** @param explanation why it is this case; null if an admin chose it against the rule */
public record PublishedCase(int start, int end, GrammarCase wordCase, String explanation) {
}
