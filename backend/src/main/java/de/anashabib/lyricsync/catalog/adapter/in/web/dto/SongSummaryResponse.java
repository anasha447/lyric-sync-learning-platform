package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;

import java.util.UUID;

public record SongSummaryResponse(UUID id, String slug, String title, String artist, String level, int durationMs) {
    public static SongSummaryResponse from(SongSummary s) {
        return new SongSummaryResponse(s.id(), s.slug(), s.title(), s.artistName(),
                s.level() == null ? null : s.level().name(), s.durationMs());
    }
}
