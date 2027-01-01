package de.anashabib.lyricsync.statistics.adapter.out.persistence;

import de.anashabib.lyricsync.statistics.application.port.out.TotalsReader;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class TotalsReaderAdapter implements TotalsReader {

    private static final RowMapper<LookedUp> LOOKED_UP =
            (row, number) -> new LookedUp(row.getObject("id", UUID.class), row.getString("word"), row.getLong("times"));

    private final JdbcTemplate jdbc;

    @Override
    public Map<UUID, Listens> listens(LocalDate today, LocalDate monthStart) {
        Map<UUID, Listens> songs = new HashMap<>();
        jdbc.query("""
                SELECT song_id, coalesce(sum(listens) FILTER (WHERE day = ?), 0) AS today,
                       coalesce(sum(listens) FILTER (WHERE day >= ?), 0) AS month,
                       sum(listens) AS total, sum(full_listens) AS full_listens
                FROM statistics.song_listens GROUP BY song_id
                """, row -> {
            songs.put(row.getObject("song_id", UUID.class),
                    new Listens(row.getLong("today"), row.getLong("month"), row.getLong("total"), row.getLong("full_listens")));
        }, today, monthStart);
        return songs;
    }

    @Override
    public List<LookedUp> words(LocalDate since, int most) {
        return jdbc.query("""
                SELECT entry_id AS id, min(word) AS word, sum(times) AS times
                FROM statistics.word_lookups WHERE entry_id IS NOT NULL AND day >= ?
                GROUP BY entry_id ORDER BY times DESC, word LIMIT ?
                """, LOOKED_UP, since, most);
    }

    @Override
    public List<LookedUp> wordsWithoutMeaning(LocalDate since) {
        return jdbc.query("""
                SELECT song_id AS id, word, sum(times) AS times
                FROM statistics.word_lookups WHERE entry_id IS NULL AND day >= ?
                GROUP BY song_id, word
                """, LOOKED_UP, since);
    }

    @Override
    public List<Searched> searches(LocalDate since, int most) {
        return jdbc.query("""
                SELECT text, sum(times) AS times FROM statistics.searches WHERE day >= ?
                GROUP BY text ORDER BY times DESC, text LIMIT ?
                """, (row, number) -> new Searched(row.getString("text"), row.getLong("times")), since, most);
    }

    @Override
    public Map<UUID, Long> replays(UUID songId, LocalDate since) {
        Map<UUID, Long> lines = new HashMap<>();
        jdbc.query("""
                SELECT line_id, sum(times) AS times FROM statistics.line_replays WHERE song_id = ? AND day >= ? GROUP BY line_id
                """, row -> {
            lines.put(row.getObject("line_id", UUID.class), row.getLong("times"));
        }, songId, since);
        return lines;
    }
}
