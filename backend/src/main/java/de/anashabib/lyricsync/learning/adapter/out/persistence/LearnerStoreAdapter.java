package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Repository
@RequiredArgsConstructor
class LearnerStoreAdapter implements LearnerStore {

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public void add(Learner learner) {
        // "deleted" can't come in between: it waits for this lock, or we for its end
        jdbc.sql("SELECT pg_advisory_xact_lock_shared(hashtextextended(?, 0))").param(learner.accountId().toString()).query(row -> { });
        if (jdbc.sql("SELECT EXISTS (SELECT FROM learning.deleted_account WHERE account_id = ?)")
                .param(learner.accountId()).query(Boolean.class).single()) {
            throw new AccountDeletedException();
        }
        values(jdbc.sql("""
                INSERT INTO learning.learner (account_id, display_name, cefr_level, learning_reasons, timezone,
                                              playback_speed, gender_colours, hints_seen, created_at, guest_imported_at)
                VALUES (:id, :name, :level, :reasons, :timezone, :speed, :colours, :hints, :createdAt, :importedAt)
                ON CONFLICT (account_id) DO NOTHING
                """), learner)
                .param("createdAt", Timestamp.from(learner.createdAt()))
                .update();
    }

    @Override
    public Learner get(UUID accountId) {
        return find("SELECT * FROM learning.learner WHERE account_id = ?", accountId);
    }

    @Override
    public Learner getToChange(UUID accountId) {
        return find("SELECT * FROM learning.learner WHERE account_id = ? FOR UPDATE", accountId);
    }

    @Override
    public void save(Learner learner) {
        values(jdbc.sql("""
                UPDATE learning.learner
                SET display_name = :name, cefr_level = :level, learning_reasons = :reasons, timezone = :timezone,
                    playback_speed = :speed, gender_colours = :colours, hints_seen = :hints, guest_imported_at = :importedAt
                WHERE account_id = :id
                """), learner).update();
    }

    @Override
    public boolean finishSong(UUID accountId, UUID songId, Instant now) {
        return jdbc.sql("""
                        INSERT INTO learning.song_completion AS c (learner_id, song_id, completed_at) VALUES (?, ?, ?)
                        ON CONFLICT (learner_id, song_id) DO UPDATE SET times = c.times + 1
                        RETURNING times = 1
                        """)
                .params(accountId, songId, Timestamp.from(now)).query(Boolean.class).single();
    }

    @Override
    public Set<UUID> addCompletions(UUID accountId, Collection<UUID> songIds, Instant now) {
        return jdbc.sql("""
                        INSERT INTO learning.song_completion (learner_id, song_id, completed_at)
                        SELECT :learner, song_id, :now FROM unnest(CAST(:songs AS uuid[])) AS song_id
                        ON CONFLICT (learner_id, song_id) DO NOTHING
                        RETURNING song_id
                        """)
                .param("learner", accountId)
                .param("now", Timestamp.from(now))
                .param("songs", songIds.stream().map(UUID::toString).toArray(String[]::new))
                .query(UUID.class).set();
    }

    @Override
    public Set<UUID> completedSongs(UUID accountId) {
        return jdbc.sql("SELECT song_id FROM learning.song_completion WHERE learner_id = ?").param(accountId).query(UUID.class).set();
    }

    @Override
    @Transactional
    public void delete(UUID accountId, Instant now) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))").param(accountId.toString()).query(row -> { });
        jdbc.sql("INSERT INTO learning.deleted_account (account_id, deleted_at) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(accountId, Timestamp.from(now)).update();
        jdbc.sql("DELETE FROM learning.learner WHERE account_id = ?").param(accountId).update();
    }

    @Override
    public void forgetDeletionsBefore(Instant time) {
        jdbc.sql("DELETE FROM learning.deleted_account WHERE deleted_at < ?").param(Timestamp.from(time)).update();
    }

    private static JdbcClient.StatementSpec values(JdbcClient.StatementSpec statement, Learner learner) {
        return statement
                .param("id", learner.accountId())
                .param("name", learner.displayName())
                .param("level", learner.level() == null ? null : learner.level().name())
                .param("reasons", learner.learningReasons().stream().map(Enum::name).sorted().toArray(String[]::new))
                .param("timezone", learner.timezone())
                .param("speed", learner.playbackSpeed())
                .param("colours", learner.genderColours())
                .param("hints", learner.hintsSeen().stream().sorted().toArray(String[]::new))
                .param("importedAt", learner.guestImportedAt() == null ? null : Timestamp.from(learner.guestImportedAt()));
    }

    private Learner find(String sql, UUID accountId) {
        return jdbc.sql(sql).param(accountId).query((row, number) -> {
            String level = row.getString("cefr_level");
            Timestamp importedAt = row.getTimestamp("guest_imported_at");
            return new Learner(accountId, row.getString("display_name"), level == null ? null : CefrLevel.valueOf(level),
                    texts(row, "learning_reasons").map(LearningReason::valueOf).collect(Collectors.toSet()),
                    row.getString("timezone"), row.getDouble("playback_speed"),
                    row.getBoolean("gender_colours"), Set.copyOf(texts(row, "hints_seen").toList()),
                    row.getTimestamp("created_at").toInstant(), importedAt == null ? null : importedAt.toInstant());
        }).optional().orElseThrow(AccountDeletedException::new);
    }

    private static Stream<String> texts(ResultSet row, String column) throws SQLException {
        return Stream.of((String[]) row.getArray(column).getArray());
    }
}
