package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
import de.anashabib.lyricsync.learning.domain.model.enums.Mistake;
import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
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
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class ReviewCardStoreAdapter implements ReviewCardStore {

    /** A picked word that rested waits for its song; a new or a missed one doesn't. */
    static final String NEEDS_NO_SONG = """
            g.known_in_a_row = 0 OR EXISTS (SELECT FROM learning.played_song p
                                            WHERE p.learner_id = c.learner_id AND p.song_id = c.song_id AND p.played_on >= g.due_on)
            """;

    private static final String WAITS = "g.removed_at IS NULL AND g.due_on <= :today AND (w.id IS NOT NULL OR " + NEEDS_NO_SONG + ")";
    /** A word never comes twice on one day: if it waits in both exercises, they take turns. */
    private static final String HAS_ITS_TURN = """
            NOT EXISTS (SELECT FROM learning.review_log r WHERE r.card_id = c.id AND r.day = :today AND r.exercise <> :exercise)
            AND ((CAST(:today AS date) - DATE '1970-01-01' + c.turn) % 2 = :place
                 OR NOT EXISTS (SELECT FROM learning.review_progress other WHERE other.card_id = c.id AND other.exercise <> :exercise AND\s"""
            + WAITS.replaceAll("\\bg\\.", "other.") + "))";

    private static final String SELECT = """
            SELECT c.id, c.dictionary_entry_id, g.known_in_a_row, g.due_on, w.id IS NOT NULL AS saved,
                   (SELECT count(*) FROM learning.review_log r WHERE r.card_id = c.id AND r.exercise = g.exercise) AS reviews,
                   ARRAY(SELECT line_id
                         FROM (SELECT s.line_id, s.created_at FROM learning.sighting s WHERE s.saved_word_id = w.id
                               UNION ALL
                               SELECT c.line_id, c.created_at WHERE c.line_id IS NOT NULL) AS heard
                         GROUP BY line_id ORDER BY max(created_at) DESC, line_id) AS lines
            FROM learning.review_card c
            JOIN learning.review_progress g ON g.card_id = c.id AND g.exercise = :exercise
            LEFT JOIN learning.saved_word w ON w.learner_id = c.learner_id AND w.dictionary_entry_id = c.dictionary_entry_id
            WHERE c.learner_id = :learner AND g.removed_at IS NULL
            """;

    private final JdbcClient jdbc;

    @Override
    public boolean addSaved(UUID accountId, UUID entryId, LocalDate today, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.review_card (id, learner_id, dictionary_entry_id, turn, created_at)
                        VALUES (:id, :learner, :entry, :turn, :now) ON CONFLICT (learner_id, dictionary_entry_id) DO NOTHING
                        """)
                .param("id", UUID.randomUUID()).param("learner", accountId).param("entry", entryId)
                .param("turn", turn(Exercise.CARD, today)).param("now", Timestamp.from(now)).update();
        return start(accountId, entryId, today);
    }

    @Override
    public void addPicked(UUID accountId, UUID songId, HeardWord word, Exercise first, LocalDate today, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.review_card (id, learner_id, dictionary_entry_id, song_id, line_id, turn, created_at)
                        VALUES (:id, :learner, :entry, :song, :line, :turn, :now)
                        """)
                .param("id", UUID.randomUUID()).param("learner", accountId).param("entry", word.entryId())
                .param("song", songId).param("line", word.lineId()).param("turn", turn(first, today)).param("now", Timestamp.from(now))
                .update();
        start(accountId, word.entryId(), today);
    }

    @Override
    public List<Untouched> untouched(UUID accountId, List<UUID> cardIds) {
        return jdbc.sql("""
                        SELECT c.id, c.song_id, c.created_at
                        FROM learning.review_card c
                        WHERE c.learner_id = :learner AND c.id = ANY(:ids::uuid[]) AND c.song_id IS NOT NULL
                          AND NOT EXISTS (SELECT FROM learning.review_log r WHERE r.card_id = c.id)
                          AND NOT EXISTS (SELECT FROM learning.review_progress g WHERE g.card_id = c.id AND (g.removed_at IS NOT NULL OR g.known_in_a_row > 0))
                          AND NOT EXISTS (SELECT FROM learning.saved_word w
                                          WHERE w.learner_id = c.learner_id AND w.dictionary_entry_id = c.dictionary_entry_id)
                        """)
                .param("learner", accountId).param("ids", cardIds.stream().map(UUID::toString).toArray(String[]::new))
                .query((row, number) -> new Untouched(row.getObject("id", UUID.class), row.getObject("song_id", UUID.class),
                        row.getTimestamp("created_at").toInstant())).list();
    }

    @Override
    public void takeBack(UUID accountId, UUID cardId) {
        jdbc.sql("DELETE FROM learning.review_card WHERE id = ? AND learner_id = ?").params(cardId, accountId).update();
    }

    @Override
    public int pickedSince(UUID accountId, Instant start) {
        return jdbc.sql("SELECT count(*) FROM learning.review_card WHERE learner_id = ? AND song_id IS NOT NULL AND created_at >= ?")
                .params(accountId, Timestamp.from(start)).query(Integer.class).single();
    }

    @Override
    public Set<UUID> entries(UUID accountId) {
        return jdbc.sql("SELECT dictionary_entry_id FROM learning.review_card WHERE learner_id = :learner")
                .param("learner", accountId).query(UUID.class).set();
    }

    @Override
    public List<ReviewCard> findDue(UUID accountId, Exercise exercise, LocalDate today) {
        return jdbc.sql(SELECT + "AND " + WAITS + " AND " + HAS_ITS_TURN + " ORDER BY g.due_on, c.created_at, c.id")
                .param("learner", accountId).param("exercise", exercise.name()).param("place", exercise.ordinal()).param("today", today)
                .query(ReviewCardStoreAdapter::card).list();
    }

    @Override
    public Optional<ReviewCard> find(UUID accountId, UUID cardId, Exercise exercise) {
        return jdbc.sql(SELECT + "AND c.id = :id").param("learner", accountId).param("exercise", exercise.name()).param("id", cardId)
                .query(ReviewCardStoreAdapter::card).optional();
    }

    @Override
    public void answer(ReviewCard card, Exercise exercise, Recall recall, Mistake mistake, ReviewProgress next, LocalDate today, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.review_log (card_id, exercise, day, known, helped, mistake, known_before, due_before, reviewed_at)
                        VALUES (:id, :exercise, :today, :known, :helped, :mistake, :knownBefore, :dueBefore, :now)
                        """)
                .param("id", card.id()).param("exercise", exercise.name()).param("today", today).param("known", recall == Recall.KNOWN)
                .param("helped", recall == Recall.HELPED).param("mistake", mistake == null ? null : mistake.name(), Types.VARCHAR)
                .param("knownBefore", card.progress().known()).param("dueBefore", card.progress().dueOn())
                .param("now", Timestamp.from(now)).update();
        jdbc.sql("UPDATE learning.review_progress SET known_in_a_row = :known, due_on = :due WHERE card_id = :id AND exercise = :exercise")
                .param("exercise", exercise.name()).param("known", next.known()).param("due", next.dueOn()).param("id", card.id()).update();
    }

    @Override
    public boolean undo(UUID accountId, UUID cardId, Exercise exercise, LocalDate today) {
        return jdbc.sql("""
                        WITH undone AS (
                            DELETE FROM learning.review_log r USING learning.review_card c, learning.review_progress p
                            WHERE r.card_id = :id AND r.exercise = :exercise AND r.day = :today
                              AND c.id = r.card_id AND c.learner_id = :learner
                              AND p.card_id = c.id AND p.exercise = r.exercise AND p.removed_at IS NULL
                            RETURNING r.card_id, r.exercise, r.known_before, r.due_before
                        )
                        UPDATE learning.review_progress g SET known_in_a_row = undone.known_before, due_on = undone.due_before
                        FROM undone WHERE g.card_id = undone.card_id AND g.exercise = undone.exercise
                        """)
                .param("id", cardId).param("exercise", exercise.name()).param("today", today).param("learner", accountId).update() == 1;
    }

    @Override
    public boolean remove(UUID accountId, UUID cardId, Exercise exercise, Instant now) {
        return jdbc.sql("""
                        UPDATE learning.review_progress g SET removed_at = :now FROM learning.review_card c
                        WHERE c.id = g.card_id AND c.id = :id AND c.learner_id = :learner AND g.exercise = :exercise AND g.removed_at IS NULL
                        """)
                .param("now", Timestamp.from(now)).param("id", cardId).param("learner", accountId).param("exercise", exercise.name())
                .update() == 1;
    }

    @Override
    public void removeEntry(UUID accountId, UUID entryId, Instant now) {
        jdbc.sql("""
                        UPDATE learning.review_progress g SET removed_at = :now FROM learning.review_card c
                        WHERE c.id = g.card_id AND c.learner_id = :learner AND c.dictionary_entry_id = :entry AND g.removed_at IS NULL
                        """)
                .param("now", Timestamp.from(now)).param("learner", accountId).param("entry", entryId).update();
    }

    /** So that the word comes in this exercise on this day. */
    private static int turn(Exercise first, LocalDate today) {
        return Math.floorMod(first.ordinal() - today.toEpochDay(), 2);
    }

    /** At the beginning, due today, in every exercise it isn't in. @return false if it is in all of them */
    private boolean start(UUID accountId, UUID entryId, LocalDate today) {
        return jdbc.sql("""
                        INSERT INTO learning.review_progress AS g (card_id, exercise, known_in_a_row, due_on)
                        SELECT c.id, exercise, 0, :today
                        FROM learning.review_card c, unnest(:exercises::text[]) AS exercise
                        WHERE c.learner_id = :learner AND c.dictionary_entry_id = :entry
                        ON CONFLICT (card_id, exercise)
                        DO UPDATE SET known_in_a_row = 0, due_on = excluded.due_on, removed_at = NULL WHERE g.removed_at IS NOT NULL
                        """)
                .param("learner", accountId).param("entry", entryId).param("today", today)
                .param("exercises", Arrays.stream(Exercise.values()).map(Exercise::name).toArray(String[]::new)).update() > 0;
    }

    private static ReviewCard card(ResultSet row, int number) throws SQLException {
        return new ReviewCard(row.getObject("id", UUID.class), row.getObject("dictionary_entry_id", UUID.class),
                new ReviewProgress(row.getInt("known_in_a_row"), row.getObject("due_on", LocalDate.class)),
                row.getBoolean("saved"), List.of((UUID[]) row.getArray("lines").getArray()), row.getInt("reviews"));
    }
}
