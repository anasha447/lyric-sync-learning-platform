package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.AllSongs;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class AllSongsAdapter implements AllSongs {

    private final JdbcTemplate jdbc;

    @Override
    public List<Title> titles() {
        return jdbc.query("SELECT id, slug, title, status = 'PUBLISHED' AS published FROM catalog.song",
                (row, number) -> new Title(row.getObject("id", UUID.class), row.getString("slug"), row.getString("title"), row.getBoolean("published")));
    }

    @Override
    public Optional<Map<UUID, LineText>> linesOf(UUID songId) {
        Map<UUID, LineText> lines = new HashMap<>();
        jdbc.query("SELECT id, line_index, raw_text, contextual_translation FROM catalog.song_line WHERE song_id = ?", row -> {
            lines.put(row.getObject("id", UUID.class),
                    new LineText(row.getInt("line_index"), row.getString("raw_text"), row.getString("contextual_translation")));
        }, songId);
        return lines.isEmpty() ? Optional.empty() : Optional.of(lines); // every song has lines
    }

    @Override
    public Map<UUID, Set<String>> wordsWithoutMeaning(Collection<UUID> songIds) {
        Map<UUID, Set<String>> words = new HashMap<>();
        jdbc.query("""
                SELECT DISTINCT l.song_id, t.surface
                FROM catalog.token t JOIN catalog.song_line l ON l.id = t.line_id
                WHERE l.song_id = ANY (?) AND t.match_status = 'UNMATCHED'
                """, statement -> statement.setArray(1, statement.getConnection().createArrayOf("uuid", songIds.toArray())),
                row -> {
                    words.computeIfAbsent(row.getObject("song_id", UUID.class), song -> new HashSet<>()).add(row.getString("surface"));
                });
        return words;
    }
}
