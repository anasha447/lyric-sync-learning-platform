package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore;
import de.anashabib.lyricsync.learning.domain.model.HeardWord;
import de.anashabib.lyricsync.learning.domain.model.ReviewCard;
import de.anashabib.lyricsync.learning.domain.model.ReviewProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class ReviewCardStoreAdapter implements ReviewCardStore {

    private static final String SELECT = """
            SELECT c.id, c.dictionary_entry_id, c.known_in_a_row, c.due_on, w.id IS NOT NULL AS saved,
                   (SELECT count(*) FROM learning.review_log r WHERE r.card_id = c.id) AS reviews,
                   ARRAY(SELECT line_id
                         FROM (SELECT s.line_id, s.created_at FROM learning.sighting s WHERE s.saved_word_id = w.id
                               UNION ALL
                               SELECT c.line_id, c.created_at WHERE c.line_id IS NOT NULL) AS heard
                         GROUP BY line_id ORDER BY max(created_at) DESC, line_id) AS lines
            FROM learning.review_card c
            LEFT JOIN learning.saved_word w ON w.learner_id = c.learner_id AND w.dictionary_entry_id = c.dictionary_entry_id
            WHERE c.learner_id = :learner AND c.removed_at IS NULL
            """;

    private final JdbcClient jdbc;

    @Override
    public void addSaved(UUID accountId, UUID entryId, LocalDate today, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.review_card AS c (id, learner_id, dictionary_entry_id, known_in_a_row, due_on, created_at)
                        VALUES (:id, :learner, :entry, 0, :today, :now)
                        ON CONFLICT (learner_id, dictionary_entry_id)
                        DO UPDATE SET removed_at = NULL, known_in_a_row = 0, due_on = excluded.due_on WHERE c.removed_at IS NOT NULL
                        """)
                .param("id", UUID.randomUUID()).param("learner", accountId).param("entry", entryId)
                .param("today", today).param("now", Timestamp.from(now))
                .update();
    }

    @Override
    public void addPicked(UUID accountId, UUID songId, List<HeardWord> words, LocalDate today, Instant now) {
        for (HeardWord word : words) { // five at most
            jdbc.sql("""
                            INSERT INTO learning.review_card (id, learner_id, dictionary_entry_id, known_in_a_row, due_on, song_id, line_id, created_at)
                            VALUES (:id, :learner, :entry, 0, :today, :song, :line, :now)
                            """)
                    .param("id", UUID.randomUUID()).param("learner", accountId).param("entry", word.entryId())
                    .param("today", today).param("song", songId).param("line", word.lineId()).param("now", Timestamp.from(now))
                    .update();
        }
    }

    @Override
    public void dropUntouched(UUID accountId, UUID songId) {
        jdbc.sql("""
                        DELETE FROM learning.review_card c
                        WHERE c.learner_id = :learner AND c.song_id = :song AND c.removed_at IS NULL
                          AND NOT EXISTS (SELECT FROM learning.review_log r WHERE r.card_id = c.id)
                          AND NOT EXISTS (SELECT FROM learning.saved_word w
                                          WHERE w.learner_id = c.learner_id AND w.dictionary_entry_id = c.dictionary_entry_id)
                        """)
                .param("learner", accountId).param("song", songId).update();
    }

    @Override
    public Taken takenFrom(UUID accountId, UUID songId) {
        return jdbc.sql("""
                        WITH saved AS (
                            SELECT DISTINCT w.dictionary_entry_id AS entry
                            FROM learning.saved_word w JOIN learning.sighting s ON s.saved_word_id = w.id
                            WHERE w.learner_id = :learner AND s.song_id = :song
                        )
                        SELECT (SELECT count(*) FROM saved) AS saved,
                               (SELECT count(*) FROM (SELECT entry FROM saved UNION
                                                      SELECT dictionary_entry_id FROM learning.review_card
                                                      WHERE learner_id = :learner AND song_id = :song) AS every) AS all_words
                        """)
                .param("learner", accountId).param("song", songId)
                .query((row, number) -> new Taken(row.getInt("saved"), row.getInt("all_words"))).single();
    }

    @Override
    public Set<UUID> entries(UUID accountId) {
        return jdbc.sql("SELECT dictionary_entry_id FROM learning.review_card WHERE learner_id = :learner")
                .param("learner", accountId).query(UUID.class).set();
    }

    @Override
    public List<ReviewCard> findDue(UUID accountId, LocalDate today) {
        return jdbc.sql(SELECT + "AND c.due_on <= :today ORDER BY c.due_on, c.created_at, c.id")
                .param("learner", accountId).param("today", today).query(ReviewCardStoreAdapter::card).list();
    }

    @Override
    public Optional<ReviewCard> find(UUID accountId, UUID cardId) {
        return jdbc.sql(SELECT + "AND c.id = :id").param("learner", accountId).param("id", cardId)
                .query(ReviewCardStoreAdapter::card).optional();
    }

    @Override
    public void answer(ReviewCard card, boolean known, ReviewProgress next, LocalDate today, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.review_log (card_id, day, known, known_before, due_before, reviewed_at)
                        VALUES (:id, :today, :known, :knownBefore, :dueBefore, :now)
                        """)
                .param("id", card.id()).param("today", today).param("known", known)
                .param("knownBefore", card.progress().known()).param("dueBefore", card.progress().dueOn())
                .param("now", Timestamp.from(now)).update();
        jdbc.sql("UPDATE learning.review_card SET known_in_a_row = :known, due_on = :due WHERE id = :id")
                .param("known", next.known()).param("due", next.dueOn()).param("id", card.id()).update();
    }

    @Override
    public boolean undo(UUID accountId, UUID cardId, LocalDate today) {
        return jdbc.sql("""
                        WITH undone AS (
                            DELETE FROM learning.review_log r USING learning.review_card c
                            WHERE r.card_id = :id AND r.day = :today
                              AND c.id = r.card_id AND c.learner_id = :learner AND c.removed_at IS NULL
                            RETURNING r.card_id, r.known_before, r.due_before
                        )
                        UPDATE learning.review_card c SET known_in_a_row = undone.known_before, due_on = undone.due_before
                        FROM undone WHERE c.id = undone.card_id
                        """)
                .param("id", cardId).param("today", today).param("learner", accountId).update() == 1;
    }

    @Override
    public boolean remove(UUID accountId, UUID cardId, Instant now) {
        return jdbc.sql("UPDATE learning.review_card SET removed_at = :now WHERE id = :id AND learner_id = :learner AND removed_at IS NULL")
                .param("now", Timestamp.from(now)).param("id", cardId).param("learner", accountId).update() == 1;
    }

    @Override
    public void removeEntry(UUID accountId, UUID entryId, Instant now) {
        jdbc.sql("""
                        UPDATE learning.review_card SET removed_at = :now
                        WHERE learner_id = :learner AND dictionary_entry_id = :entry AND removed_at IS NULL
                        """)
                .param("now", Timestamp.from(now)).param("learner", accountId).param("entry", entryId).update();
    }

    private static ReviewCard card(ResultSet row, int number) throws SQLException {
        return new ReviewCard(row.getObject("id", UUID.class), row.getObject("dictionary_entry_id", UUID.class),
                new ReviewProgress(row.getInt("known_in_a_row"), row.getObject("due_on", LocalDate.class)),
                row.getBoolean("saved"), List.of((UUID[]) row.getArray("lines").getArray()), row.getInt("reviews"));
    }
}
