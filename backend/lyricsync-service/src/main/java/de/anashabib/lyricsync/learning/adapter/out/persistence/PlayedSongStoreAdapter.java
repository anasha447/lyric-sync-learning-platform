package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.PlayedSongStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class PlayedSongStoreAdapter implements PlayedSongStore {

    private final JdbcClient jdbc;

    @Override
    public void played(UUID accountId, UUID songId, LocalDate today, int words, Instant now) {
        jdbc.sql("""
                        INSERT INTO learning.played_song AS p (learner_id, song_id, played_on, played_at, words_left)
                        SELECT :learner, :song, :today, :now, greatest(0, :words - count(DISTINCT w.id))
                        FROM learning.saved_word w JOIN learning.sighting s ON s.saved_word_id = w.id
                        WHERE w.learner_id = :learner AND s.song_id = :song
                        ON CONFLICT (learner_id, song_id) DO UPDATE
                        SET words_left = CASE WHEN p.played_on < excluded.played_on THEN :words ELSE p.words_left END,
                            played_on = excluded.played_on, played_at = excluded.played_at
                        """)
                .param("learner", accountId).param("song", songId).param("today", today).param("words", words)
                .param("now", Timestamp.from(now)).update();
    }

    @Override
    public List<Source> sources(UUID accountId, int most) {
        return jdbc.sql("""
                        SELECT song_id, words_left FROM learning.played_song
                        WHERE learner_id = ? AND words_left > 0 ORDER BY played_at DESC, song_id LIMIT ?
                        """)
                .params(accountId, most)
                .query((row, number) -> new Source(row.getObject("song_id", UUID.class), row.getInt("words_left"))).list();
    }

    @Override
    public void gaveWords(UUID accountId, UUID songId, int words) {
        jdbc.sql("UPDATE learning.played_song SET words_left = greatest(0, words_left - ?) WHERE learner_id = ? AND song_id = ?")
                .params(words, accountId, songId).update();
    }

    @Override
    public void isUsedUp(UUID accountId, UUID songId) {
        jdbc.sql("UPDATE learning.played_song SET words_left = 0 WHERE learner_id = ? AND song_id = ?").params(accountId, songId).update();
    }

    @Override
    public List<Waiting> waiting(UUID accountId, LocalDate today) {
        return jdbc.sql("""
                        SELECT c.song_id, count(DISTINCT c.id) AS words
                        FROM learning.review_card c JOIN learning.review_progress g ON g.card_id = c.id
                        WHERE c.learner_id = :learner AND g.removed_at IS NULL AND c.song_id IS NOT NULL AND g.due_on <= :today
                          AND NOT EXISTS (SELECT FROM learning.saved_word w
                                          WHERE w.learner_id = c.learner_id AND w.dictionary_entry_id = c.dictionary_entry_id)
                          AND NOT (""" + ReviewCardStoreAdapter.NEEDS_NO_SONG + """
                        )
                        GROUP BY c.song_id ORDER BY words DESC, c.song_id
                        """)
                .param("learner", accountId).param("today", today)
                .query((row, number) -> new Waiting(row.getObject("song_id", UUID.class), row.getInt("words"))).list();
    }
}
