package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongSummary;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.out.SongOverviewPort;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class SongOverviewAdapter implements SongOverviewPort {

    private final JdbcTemplate jdbc;

    @Override
    @Transactional(readOnly = true)
    public SongPage<AdminSongSummary> findAll(AdminSongOrder order, int page, int size) {
        String sorting = switch (order) {
            case NEWEST -> "s.created_at DESC, s.slug";
            case TITLE -> "catalog.search_text(s.title), s.slug"; // otherwise "Über" would come after "Zwei"
        };
        List<AdminSongSummary> songs = jdbc.query("""
                SELECT s.id, s.slug, s.title, a.name AS artist, s.cefr_level, s.status, s.failure_reason, s.duration_ms,
                       s.cover_key, s.created_at,
                       (SELECT count(*) FROM catalog.song_line l JOIN catalog.token t ON t.line_id = l.id
                        WHERE l.song_id = s.id AND t.match_status = 'UNMATCHED') AS unmatched,
                       (SELECT c.state FROM catalog.lyrics_check c WHERE c.song_id = s.id) AS lyrics_check,
                       (SELECT count(*) FROM catalog.lyrics_mark m WHERE m.song_id = s.id AND m.decision IS NULL
                        AND EXISTS (SELECT 1 FROM catalog.song_line l WHERE l.song_id = s.id AND l.raw_text = m.line_text)) AS open_marks
                FROM catalog.song s
                JOIN catalog.artist a ON a.id = s.artist_id
                ORDER BY %s
                LIMIT ? OFFSET ?
                """.formatted(sorting), (row, number) -> new AdminSongSummary(row.getObject("id", UUID.class), row.getString("slug"),
                row.getString("title"), row.getString("artist"), row.getString("cefr_level"), row.getString("status"),
                row.getString("failure_reason"), row.getInt("duration_ms"), row.getInt("unmatched"),
                row.getString("lyrics_check"), row.getInt("open_marks"),
                row.getString("cover_key"), row.getTimestamp("created_at").toInstant()), size, (long) page * size);
        return new SongPage<>(songs, page, size, jdbc.queryForObject("SELECT count(*) FROM catalog.song", Long.class));
    }
}
