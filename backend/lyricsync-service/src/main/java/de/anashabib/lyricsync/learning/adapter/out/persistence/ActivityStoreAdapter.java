package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.ActivityStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class ActivityStoreAdapter implements ActivityStore {

    private final JdbcClient jdbc;

    @Override
    public void addSongDay(UUID accountId, LocalDate day) {
        jdbc.sql("INSERT INTO learning.song_day (learner_id, day) VALUES (:learner, :day) ON CONFLICT DO NOTHING")
                .param("learner", accountId).param("day", day).update();
    }

    @Override
    public Set<LocalDate> songDays(UUID accountId, LocalDate start, LocalDate end) {
        return ask("SELECT day FROM learning.song_day WHERE learner_id = :learner AND day BETWEEN :start AND :end", accountId, start, end)
                .query(LocalDate.class).set();
    }

    @Override
    public Map<LocalDate, Integer> reviewedWords(UUID accountId, LocalDate start, LocalDate end) {
        Map<LocalDate, Integer> words = new HashMap<>();
        ask("""
                SELECT r.day, count(DISTINCT r.card_id) AS words
                FROM learning.review_log r JOIN learning.review_card c ON c.id = r.card_id
                WHERE c.learner_id = :learner AND r.day BETWEEN :start AND :end
                GROUP BY r.day
                """, accountId, start, end)
                .query(row -> {
                    words.put(row.getObject("day", LocalDate.class), row.getInt("words"));
                });
        return words;
    }

    @Override
    public Answers answers(UUID accountId, LocalDate start, LocalDate end) {
        return ask("""
                SELECT count(*) FILTER (WHERE known) AS known, count(*) FILTER (WHERE NOT known) AS not_yet
                FROM (SELECT DISTINCT ON (r.card_id) r.known
                      FROM learning.review_log r JOIN learning.review_card c ON c.id = r.card_id
                      WHERE c.learner_id = :learner AND r.day BETWEEN :start AND :end
                      ORDER BY r.card_id, r.day DESC, r.reviewed_at DESC) AS last_answers
                """, accountId, start, end)
                .query((row, number) -> new Answers(row.getInt("known"), row.getInt("not_yet"))).single();
    }

    @Override
    public int learnedWords(UUID accountId) {
        return jdbc.sql("""
                        SELECT count(DISTINCT c.id) FROM learning.review_card c JOIN learning.review_progress g ON g.card_id = c.id
                        WHERE c.learner_id = :learner AND g.due_on IS NULL AND c.removed_at IS NULL
                        """)
                .param("learner", accountId).query(Integer.class).single();
    }

    private JdbcClient.StatementSpec ask(String sql, UUID accountId, LocalDate start, LocalDate end) {
        return jdbc.sql(sql).param("learner", accountId).param("start", start).param("end", end);
    }
}
