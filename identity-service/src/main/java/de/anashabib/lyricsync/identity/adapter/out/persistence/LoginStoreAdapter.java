package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import de.anashabib.lyricsync.identity.domain.model.Login;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class LoginStoreAdapter implements LoginStore {

    private static final Duration KEEP_USED_TOKENS = Duration.ofDays(30); // longer than any browser keeps its cookie

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public void start(Login login, String refreshToken, Instant now) {
        jdbc.sql("INSERT INTO identity.login (id, account_id, keep_signed_in, created_at, expires_at) VALUES (?, ?, ?, ?, ?)")
                .params(login.id(), login.accountId(), login.keepSignedIn(), Timestamp.from(now), Timestamp.from(login.expiresAt()))
                .update();
        addToken(login.id(), refreshToken, now);
    }

    @Override
    public Optional<Found> findAndLock(String refreshToken) {
        // both rows: a second tab waits here, and then sees what the first one has changed
        return jdbc.sql("""
                        SELECT l.id, l.account_id, l.keep_signed_in, l.created_at, l.expires_at, t.replaced_at
                        FROM identity.refresh_token t JOIN identity.login l ON l.id = t.login_id
                        WHERE t.token_hash = ? FOR UPDATE
                        """)
                .param(Sha256.of(refreshToken))
                .query((row, number) -> {
                    Timestamp replacedAt = row.getTimestamp("replaced_at");
                    return new Found(
                            new Login(row.getObject("id", UUID.class), row.getObject("account_id", UUID.class),
                                    row.getBoolean("keep_signed_in"), row.getTimestamp("created_at").toInstant(), row.getTimestamp("expires_at").toInstant()),
                            replacedAt == null ? null : replacedAt.toInstant());
                })
                .optional();
    }

    @Override
    public void renew(Login login, String oldToken, String newToken, Instant now) {
        jdbc.sql("UPDATE identity.login SET expires_at = ? WHERE id = ?")
                .params(Timestamp.from(login.expiresAt()), login.id()).update();
        // the first use counts; the second tab doesn't get another 30 seconds
        jdbc.sql("UPDATE identity.refresh_token SET replaced_at = COALESCE(replaced_at, ?) WHERE token_hash = ?")
                .params(Timestamp.from(now), Sha256.of(oldToken)).update();
        addToken(login.id(), newToken, now);
    }

    @Override
    public void end(UUID loginId) {
        jdbc.sql("DELETE FROM identity.login WHERE id = ?").param(loginId).update();
    }

    @Override
    public void endAll(UUID accountId) {
        jdbc.sql("DELETE FROM identity.login WHERE account_id = ?").param(accountId).update();
    }

    @Override
    public void endOthers(UUID accountId, UUID loginId) {
        jdbc.sql("DELETE FROM identity.login WHERE account_id = ? AND id <> ?").params(accountId, loginId).update();
    }

    @Override
    public int deleteOld(Instant now) {
        jdbc.sql("DELETE FROM identity.refresh_token WHERE replaced_at < ?")
                .param(Timestamp.from(now.minus(KEEP_USED_TOKENS))).update();
        return jdbc.sql("DELETE FROM identity.login WHERE expires_at <= ?").param(Timestamp.from(now)).update();
    }

    private void addToken(UUID loginId, String token, Instant now) {
        jdbc.sql("INSERT INTO identity.refresh_token (token_hash, login_id, created_at) VALUES (?, ?, ?)")
                .params(Sha256.of(token), loginId, Timestamp.from(now)).update();
    }
}
