package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.LearnerOverviewReader;
import de.anashabib.lyricsync.learning.application.port.out.dto.LearnerFacts;
import de.anashabib.lyricsync.learning.application.port.out.dto.LearnerFacts.FinishedSong;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class LearnerOverviewReaderAdapter implements LearnerOverviewReader {

    private final JdbcClient jdbc;

    @Override
    public Map<UUID, NameAndLevel> namesOf(Collection<UUID> accountIds) {
        Map<UUID, NameAndLevel> names = new HashMap<>();
        jdbc.sql("SELECT account_id, display_name, cefr_level FROM learning.learner WHERE account_id = ANY (CAST(? AS uuid[]))")
                .param(accountIds.stream().map(UUID::toString).toArray(String[]::new))
                .query(row -> {
                    names.put(row.getObject("account_id", UUID.class), new NameAndLevel(row.getString("display_name"), row.getString("cefr_level")));
                });
        return names;
    }

    @Override
    public LearnerFacts factsOf(UUID accountId) {
        List<FinishedSong> songs = jdbc.sql("""
                        SELECT song_id, times, completed_at FROM learning.song_completion
                        WHERE learner_id = ? ORDER BY times DESC, completed_at DESC, song_id
                        """)
                .param(accountId)
                .query((row, number) -> new FinishedSong(row.getObject("song_id", UUID.class), row.getInt("times"),
                        row.getTimestamp("completed_at").toInstant())).list();
        return jdbc.sql("""
                        SELECT display_name, cefr_level, learning_reasons,
                               (SELECT count(*) FROM learning.saved_word WHERE learner_id = :id) AS saved_words,
                               (SELECT count(*) FROM learning.favourite WHERE learner_id = :id) AS favourites,
                               GREATEST((SELECT max(day) FROM learning.song_day WHERE learner_id = :id),
                                        (SELECT max(r.day) FROM learning.review_log r JOIN learning.review_card c ON c.id = r.card_id
                                         WHERE c.learner_id = :id)) AS last_active_on
                        FROM learning.learner WHERE account_id = :id
                        """)
                .param("id", accountId)
                .query((row, number) -> new LearnerFacts(row.getString("display_name"), row.getString("cefr_level"),
                        List.of((String[]) row.getArray("learning_reasons").getArray()), row.getObject("last_active_on", LocalDate.class),
                        row.getInt("saved_words"), row.getInt("favourites"), songs))
                .optional().orElseGet(LearnerFacts::none);
    }

    @Override
    public Map<String, Integer> countPerLevel() {
        return counts("SELECT cefr_level AS name, count(*) AS learners FROM learning.learner WHERE cefr_level IS NOT NULL GROUP BY cefr_level");
    }

    @Override
    public Map<String, Integer> countPerReason() {
        return counts("SELECT reason AS name, count(*) AS learners FROM learning.learner, unnest(learning_reasons) AS reason GROUP BY reason");
    }

    private Map<String, Integer> counts(String sql) {
        Map<String, Integer> counts = new HashMap<>();
        jdbc.sql(sql).query(row -> {
            counts.put(row.getString("name"), row.getInt("learners"));
        });
        return counts;
    }
}
