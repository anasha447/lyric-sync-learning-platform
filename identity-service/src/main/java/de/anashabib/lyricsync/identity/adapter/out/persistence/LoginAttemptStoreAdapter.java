package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.LoginAttempts;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

@Repository
@RequiredArgsConstructor
class LoginAttemptStoreAdapter implements LoginAttemptStore {

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public Duration count(EmailAddress email, Instant now) {
        byte[] key = Sha256.of(email.value());
        // makes sure there is a row, and locks it: tries at the same moment are counted one after another
        LoginAttempts attempts = jdbc.sql("""
                        INSERT INTO identity.login_attempt (email_hash, tries, next_try_at) VALUES (?, 0, ?)
                        ON CONFLICT (email_hash) DO UPDATE SET tries = login_attempt.tries
                        RETURNING tries, next_try_at
                        """)
                .params(key, Timestamp.from(now))
                .query((row, number) -> new LoginAttempts(row.getInt("tries"), row.getTimestamp("next_try_at").toInstant()))
                .single();
        Duration wait = attempts.waitingTime(now);
        if (wait.isZero()) {
            LoginAttempts counted = attempts.another(now);
            jdbc.sql("UPDATE identity.login_attempt SET tries = ?, next_try_at = ? WHERE email_hash = ?")
                    .params(counted.tries(), Timestamp.from(counted.nextTryAt()), key).update();
        }
        return wait;
    }

    @Override
    public void forget(EmailAddress email) {
        jdbc.sql("DELETE FROM identity.login_attempt WHERE email_hash = ?").param(Sha256.of(email.value())).update();
    }

    @Override
    public void deleteOld(Instant now) {
        jdbc.sql("DELETE FROM identity.login_attempt WHERE next_try_at < ?")
                .param(Timestamp.from(now.minus(LoginAttempts.FORGOTTEN_AFTER))).update();
    }
}
