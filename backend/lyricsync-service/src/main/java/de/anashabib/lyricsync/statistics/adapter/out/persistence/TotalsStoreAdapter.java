package de.anashabib.lyricsync.statistics.adapter.out.persistence;

import de.anashabib.lyricsync.statistics.application.port.out.TotalsStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

/**
 * The database does the adding, so no report overwrites another one. Rows are always written in the same order:
 * otherwise two reports could each hold a row the other one waits for.
 */
@Repository
@RequiredArgsConstructor
class TotalsStoreAdapter implements TotalsStore {

    private static final int BATCH = 100;
    private static final int MOST_TEXTS_A_DAY = 5000;

    private final JdbcTemplate jdbc;

    @Override
    public void addListen(LocalDate day, UUID songId, boolean finished) {
        jdbc.update("""
                INSERT INTO statistics.song_listens AS total (day, song_id, listens, full_listens) VALUES (?, ?, 1, ?)
                ON CONFLICT (song_id, day) DO UPDATE
                SET listens = total.listens + 1, full_listens = total.full_listens + excluded.full_listens
                """, day, songId, finished ? 1 : 0);
    }

    @Override
    public void addLookups(LocalDate day, UUID songId, Map<Word, Integer> times) {
        List<Entry<Word, Integer>> rows = times.entrySet().stream()
                .sorted(Comparator.comparing(row -> row.getKey().text() + " " + row.getKey().entryId())).toList();
        jdbc.batchUpdate("""
                INSERT INTO statistics.word_lookups AS total (day, song_id, entry_id, word, times) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (song_id, day, word, entry_id) DO UPDATE SET times = total.times + excluded.times
                """, rows, BATCH, (statement, row) -> {
            statement.setObject(1, day);
            statement.setObject(2, songId);
            statement.setObject(3, row.getKey().entryId(), Types.OTHER);
            statement.setString(4, row.getKey().text());
            statement.setInt(5, row.getValue());
        });
    }

    @Override
    public void addSearch(LocalDate day, String text) {
        jdbc.update("""
                INSERT INTO statistics.searches AS total (day, text, times)
                SELECT ?, ?, 1
                WHERE (SELECT count(*) FROM statistics.searches WHERE day = ?) < ?
                   OR EXISTS (SELECT FROM statistics.searches WHERE day = ? AND text = ?)
                ON CONFLICT (day, text) DO UPDATE SET times = total.times + 1
                """, day, text, day, MOST_TEXTS_A_DAY, day, text);
    }

    @Override
    public void deleteSearchesBefore(LocalDate day) {
        jdbc.update("DELETE FROM statistics.searches WHERE day < ?", day);
    }

    @Override
    public void addReplays(LocalDate day, UUID songId, Map<UUID, Integer> timesByLine) {
        jdbc.batchUpdate("""
                INSERT INTO statistics.line_replays AS total (day, song_id, line_id, times) VALUES (?, ?, ?, ?)
                ON CONFLICT (song_id, day, line_id) DO UPDATE SET times = total.times + excluded.times
                """, timesByLine.entrySet().stream().sorted(Entry.comparingByKey()).toList(), BATCH, (statement, row) -> {
            statement.setObject(1, day);
            statement.setObject(2, songId);
            statement.setObject(3, row.getKey());
            statement.setInt(4, row.getValue());
        });
    }
}
