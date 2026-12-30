package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.EmailTokenStore;
import de.anashabib.lyricsync.identity.domain.model.EmailToken;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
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
class EmailTokenStoreAdapter implements EmailTokenStore {

    private static final Duration KEEP_OLD_TOKENS = Duration.ofDays(2); // the daily count needs one day

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public boolean add(EmailToken token, String secret) {
        // the lock makes requests at the same moment count one after another
        jdbc.sql("SELECT 1 FROM identity.account WHERE id = ? FOR UPDATE").param(token.accountId()).query(Integer.class).optional();
        int others = jdbc.sql("SELECT count(*) FROM identity.email_token WHERE account_id = ? AND id <> ? AND created_at > ?")
                .params(token.accountId(), token.id(), Timestamp.from(token.createdAt().minus(EmailToken.HOUR)))
                .query(Integer.class).single();
        if (others >= EmailToken.MAILS_PER_HOUR) {
            return false;
        }
        jdbc.sql("""
                        INSERT INTO identity.email_token (id, account_id, purpose, token_hash, created_at, expires_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON CONFLICT (id) DO UPDATE SET token_hash = EXCLUDED.token_hash, expires_at = EXCLUDED.expires_at
                        """)
                .params(token.id(), token.accountId(), token.purpose().name(), Sha256.of(secret),
                        Timestamp.from(token.createdAt()), Timestamp.from(token.expiresAt()))
                .update();
        return true;
    }

    @Override
    public Optional<EmailToken> find(String secret, MailPurpose purpose) {
        return jdbc.sql("SELECT * FROM identity.email_token WHERE token_hash = ? AND purpose = ?")
                .params(Sha256.of(secret), purpose.name())
                .query((row, number) -> {
                    Timestamp usedAt = row.getTimestamp("used_at");
                    return new EmailToken(row.getObject("id", UUID.class), row.getObject("account_id", UUID.class), purpose,
                            row.getTimestamp("created_at").toInstant(), row.getTimestamp("expires_at").toInstant(),
                            usedAt == null ? null : usedAt.toInstant());
                })
                .optional();
    }

    @Override
    @Transactional
    public boolean use(EmailToken token, Instant now) {
        boolean first = jdbc.sql("UPDATE identity.email_token SET used_at = ? WHERE id = ? AND used_at IS NULL")
                .params(Timestamp.from(now), token.id()).update() == 1;
        if (first) {
            useAll(token.accountId(), token.purpose(), now);
        }
        return first;
    }

    @Override
    public void useAll(UUID accountId, MailPurpose purpose, Instant now) {
        jdbc.sql("UPDATE identity.email_token SET used_at = ? WHERE account_id = ? AND purpose = ? AND used_at IS NULL")
                .params(Timestamp.from(now), accountId, purpose.name()).update();
    }

    @Override
    public int countSince(Instant time) {
        return jdbc.sql("SELECT count(*) FROM identity.email_token WHERE created_at > ?").param(Timestamp.from(time))
                .query(Integer.class).single();
    }

    @Override
    public void deleteOld(Instant now) {
        jdbc.sql("DELETE FROM identity.email_token WHERE expires_at < ?").param(Timestamp.from(now.minus(KEEP_OLD_TOKENS))).update();
    }
}
