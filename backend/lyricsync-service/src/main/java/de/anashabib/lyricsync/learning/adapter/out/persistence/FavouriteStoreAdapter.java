package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.out.FavouriteStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
class FavouriteStoreAdapter implements FavouriteStore {

    private final JdbcClient jdbc;

    @Override
    public void add(UUID accountId, UUID songId, Instant now) {
        jdbc.sql("INSERT INTO learning.favourite (learner_id, song_id, added_at) VALUES (?, ?, ?) ON CONFLICT DO NOTHING")
                .params(accountId, songId, Timestamp.from(now)).update();
    }

    @Override
    public void remove(UUID accountId, UUID songId) {
        jdbc.sql("DELETE FROM learning.favourite WHERE learner_id = ? AND song_id = ?").params(accountId, songId).update();
    }

    @Override
    public List<UUID> songsOf(UUID accountId) {
        return jdbc.sql("SELECT song_id FROM learning.favourite WHERE learner_id = ? ORDER BY added_at DESC, song_id")
                .param(accountId).query(UUID.class).list();
    }

    @Override
    public Map<UUID, Long> countPerSong() {
        return jdbc.sql("SELECT song_id, count(*) AS learners FROM learning.favourite GROUP BY song_id")
                .query((row, number) -> Map.entry(row.getObject("song_id", UUID.class), row.getLong("learners"))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
