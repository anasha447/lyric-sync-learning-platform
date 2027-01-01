package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;

import java.util.List;
import java.util.UUID;

public record SongSummaryResponse(UUID id, String slug, String title, String artist, String level, int durationMs,
                                  String coverUrl, List<CategoryResponse> categories) {
    public static SongSummaryResponse from(SongSummary s, String mediaBaseUrl) {
        return new SongSummaryResponse(s.id(), s.slug(), s.title(), s.artistName(),
                s.level() == null ? null : s.level().name(), s.durationMs(),
                s.coverKey() == null ? null : mediaBaseUrl + "/" + s.coverKey(),
                s.categories().stream().map(CategoryResponse::from).toList());
    }
}
