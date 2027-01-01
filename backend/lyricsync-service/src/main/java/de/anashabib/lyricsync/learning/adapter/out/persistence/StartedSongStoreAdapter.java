package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;
import de.anashabib.lyricsync.learning.application.port.out.StartedSongStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class StartedSongStoreAdapter implements StartedSongStore {

    private static final String UNLESS_COMPLETED = """
            INSERT INTO learning.started_song AS s (learner_id, song_id, position_ms, played_at)
            SELECT :learner, :song, :position, :playedAt
            WHERE NOT EXISTS (SELECT FROM learning.song_completion WHERE learner_id = :learner AND song_id = :song)
            """;

    private final JdbcClient jdbc;

    @Override
    public List<StartedSong> of(UUID accountId) {
        return jdbc.sql("""
                        SELECT song_id, position_ms, played_at FROM learning.started_song
                        WHERE learner_id = ? AND removed_at IS NULL ORDER BY played_at DESC, song_id
                        """)
                .param(accountId)
                .query((row, number) -> new StartedSong(row.getObject("song_id", UUID.class), row.getInt("position_ms"),
                        row.getTimestamp("played_at").toInstant())).list();
    }

    @Override
    public void played(UUID accountId, StartedSong song, Instant removedBefore) {
        values(UNLESS_COMPLETED + """
                ON CONFLICT (learner_id, song_id) DO UPDATE
                SET position_ms = excluded.position_ms, played_at = excluded.played_at, removed_at = NULL
                WHERE s.removed_at IS NULL OR s.removed_at <= :removedBefore
                """, accountId, song).param("removedBefore", Timestamp.from(removedBefore)).update();
    }

    @Override
    public void addMissing(UUID accountId, Collection<StartedSong> songs) {
        songs.forEach(song -> values(UNLESS_COMPLETED + "ON CONFLICT DO NOTHING", accountId, song).update()); // ten at most
    }

    @Override
    public void keepNewest(UUID accountId, int most) {
        jdbc.sql("""
                        DELETE FROM learning.started_song
                        WHERE learner_id = :learner AND song_id IN (
                            SELECT song_id FROM learning.started_song WHERE learner_id = :learner AND removed_at IS NULL
                            ORDER BY played_at DESC, song_id OFFSET :most)
                        """)
                .param("learner", accountId).param("most", most).update();
    }

    @Override
    public void remove(UUID accountId, UUID songId, Instant now) {
        jdbc.sql("UPDATE learning.started_song SET removed_at = ? WHERE learner_id = ? AND song_id = ? AND removed_at IS NULL")
                .params(Timestamp.from(now), accountId, songId).update();
    }

    @Override
    public void restore(UUID accountId, UUID songId) {
        jdbc.sql("UPDATE learning.started_song SET removed_at = NULL WHERE learner_id = ? AND song_id = ?").params(accountId, songId).update();
    }

    @Override
    public void completed(UUID accountId, UUID songId) {
        jdbc.sql("DELETE FROM learning.started_song WHERE learner_id = ? AND song_id = ?").params(accountId, songId).update();
    }

    @Override
    public void forgetRemovalsBefore(Instant time) {
        jdbc.sql("DELETE FROM learning.started_song WHERE removed_at <= ?").param(Timestamp.from(time)).update();
    }

    private JdbcClient.StatementSpec values(String sql, UUID accountId, StartedSong song) {
        return jdbc.sql(sql).param("learner", accountId).param("song", song.songId()).param("position", song.positionMs())
                .param("playedAt", Timestamp.from(song.playedAt()));
    }
}
