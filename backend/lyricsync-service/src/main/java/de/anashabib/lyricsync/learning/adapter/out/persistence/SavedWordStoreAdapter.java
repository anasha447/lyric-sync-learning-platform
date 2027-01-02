package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.SavedWordStore;
import de.anashabib.lyricsync.learning.domain.model.SavedWord;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class SavedWordStoreAdapter implements SavedWordStore {

    private static final String SELECT = """
            SELECT w.id, w.dictionary_entry_id, w.created_at,
                   ARRAY(SELECT s.line_id FROM learning.sighting s WHERE s.saved_word_id = w.id
                         ORDER BY s.created_at DESC, s.line_id) AS lines
            FROM learning.saved_word w
            WHERE w.learner_id = :learner
            """;

    private static final String NEWEST_FIRST = "ORDER BY w.created_at DESC, w.id";

    private final JdbcClient jdbc;

    @Override
    public UUID add(UUID accountId, UUID entryId, UUID newId, Instant now) {
        // DO NOTHING wouldn't return the existing row. This update changes nothing, but returns the row and locks it
        return jdbc.sql("""
                        INSERT INTO learning.saved_word AS w (id, learner_id, dictionary_entry_id, created_at)
                        VALUES (:id, :learner, :entry, :now)
                        ON CONFLICT (learner_id, dictionary_entry_id) DO UPDATE SET created_at = w.created_at
                        RETURNING id
                        """)
                .param("id", newId)
                .param("learner", accountId)
                .param("entry", entryId)
                .param("now", Timestamp.from(now))
                .query(UUID.class).single();
    }

    @Override
    public boolean addSighting(UUID savedWordId, UUID songId, UUID lineId, Instant now) {
        return jdbc.sql("""
                        INSERT INTO learning.sighting (saved_word_id, line_id, song_id, created_at)
                        VALUES (:word, :line, :song, :now)
                        ON CONFLICT (saved_word_id, line_id) DO NOTHING
                        """)
                .param("word", savedWordId)
                .param("line", lineId)
                .param("song", songId)
                .param("now", Timestamp.from(now))
                .update() == 1;
    }

    @Override
    public Optional<SavedWord> find(UUID accountId, UUID savedWordId) {
        return jdbc.sql(SELECT + "AND w.id = :id").param("learner", accountId).param("id", savedWordId)
                .query(SavedWordStoreAdapter::savedWord).optional();
    }

    @Override
    public List<SavedWord> find(UUID accountId, int skip, int most) {
        return jdbc.sql(SELECT + NEWEST_FIRST + " LIMIT :most OFFSET :skip")
                .param("learner", accountId).param("most", most).param("skip", skip)
                .query(SavedWordStoreAdapter::savedWord).list();
    }

    @Override
    public List<SavedWord> findAll(UUID accountId) {
        return jdbc.sql(SELECT + NEWEST_FIRST).param("learner", accountId).query(SavedWordStoreAdapter::savedWord).list();
    }

    @Override
    public long count(UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM learning.saved_word WHERE learner_id = ?").param(accountId).query(Long.class).single();
    }

    @Override
    public boolean remove(UUID accountId, UUID savedWordId) {
        return jdbc.sql("DELETE FROM learning.saved_word WHERE id = :id AND learner_id = :learner")
                .param("id", savedWordId).param("learner", accountId)
                .update() == 1;
    }

    private static SavedWord savedWord(ResultSet row, int number) throws SQLException {
        return new SavedWord(row.getObject("id", UUID.class), row.getObject("dictionary_entry_id", UUID.class),
                row.getTimestamp("created_at").toInstant(), List.of((UUID[]) row.getArray("lines").getArray()));
    }
}
