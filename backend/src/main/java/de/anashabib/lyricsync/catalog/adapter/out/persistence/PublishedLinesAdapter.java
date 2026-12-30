package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.PublishedLines;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class PublishedLinesAdapter implements PublishedLines {

    private final JdbcTemplate jdbc;

    @Override
    public Optional<WordPlace> placeOf(UUID tokenId) {
        return jdbc.query("""
                SELECT s.id AS song_id, l.id AS line_id, t.dictionary_entry_id
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                JOIN catalog.song s ON s.id = l.song_id
                WHERE t.id = ? AND s.status = 'PUBLISHED'
                """, (row, number) -> new WordPlace(row.getObject("song_id", UUID.class), row.getObject("line_id", UUID.class),
                row.getObject("dictionary_entry_id", UUID.class)), tokenId).stream().findFirst();
    }

    @Override
    public Map<UUID, Line> of(Collection<UUID> lineIds) {
        Map<UUID, Line> lines = new HashMap<>();
        jdbc.query("""
                SELECT l.id, s.slug, s.title, l.raw_text, l.contextual_translation
                FROM catalog.song_line l
                JOIN catalog.song s ON s.id = l.song_id
                WHERE l.id = ANY (?) AND s.status = 'PUBLISHED'
                """,
                statement -> statement.setArray(1, statement.getConnection().createArrayOf("uuid", lineIds.toArray())),
                row -> {
                    lines.put(row.getObject("id", UUID.class), new Line(row.getString("slug"), row.getString("title"),
                            row.getString("raw_text"), row.getString("contextual_translation")));
                });
        return lines;
    }
}
