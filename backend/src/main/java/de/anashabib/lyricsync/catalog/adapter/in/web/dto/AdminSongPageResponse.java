package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongSummary;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public record AdminSongPageResponse(List<Item> items, int page, int size, long totalItems, int totalPages) {

    /** @param unmatchedWords words the dictionary doesn't have */
    public record Item(UUID id, String slug, String title, String artist, String level, String status, String failureReason,
                       int durationMs, int unmatchedWords, String lyricsCheck, int openMarks, String coverUrl, Instant createdAt) {
        static Item from(AdminSongSummary s, UnaryOperator<String> coverUrl) {
            return new Item(s.id(), s.slug(), s.title(), s.artist(), s.level(), s.status(), s.failureReason(),
                    s.durationMs(), s.unmatchedWords(), s.lyricsCheck(), s.openMarks(), coverUrl.apply(s.coverKey()), s.createdAt());
        }
    }

    public static AdminSongPageResponse from(SongPage<AdminSongSummary> page, UnaryOperator<String> coverUrl) {
        return new AdminSongPageResponse(page.items().stream().map(song -> Item.from(song, coverUrl)).toList(),
                page.page(), page.size(), page.totalItems(), page.totalPages());
    }
}
