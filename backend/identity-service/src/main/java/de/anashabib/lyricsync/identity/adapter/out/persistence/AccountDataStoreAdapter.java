package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.AccountDataStore;
import de.anashabib.lyricsync.identity.domain.model.AccountData;
import de.anashabib.lyricsync.identity.domain.model.AccountData.RunningLogin;
import de.anashabib.lyricsync.identity.domain.model.AccountData.SentMail;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class AccountDataStoreAdapter implements AccountDataStore {

    private final JdbcClient jdbc;

    @Override
    public Optional<AccountData> find(UUID accountId) {
        var logins = jdbc.sql("SELECT created_at, expires_at, keep_signed_in FROM identity.login WHERE account_id = ? ORDER BY created_at")
                .param(accountId)
                .query((row, number) -> new RunningLogin(row.getTimestamp("created_at").toInstant(),
                        row.getTimestamp("expires_at").toInstant(), row.getBoolean("keep_signed_in"))).list();
        var mails = jdbc.sql("SELECT purpose, created_at FROM identity.email_token WHERE account_id = ? ORDER BY created_at")
                .param(accountId)
                .query((row, number) -> new SentMail(MailPurpose.valueOf(row.getString("purpose")), row.getTimestamp("created_at").toInstant())).list();
        return jdbc.sql("SELECT * FROM identity.account WHERE id = ?").param(accountId).query((row, number) -> {
            Timestamp confirmedAt = row.getTimestamp("email_verified_at");
            return new AccountData(accountId, row.getString("email"), confirmedAt == null ? null : confirmedAt.toInstant(),
                    Role.valueOf(row.getString("role")), row.getTimestamp("created_at").toInstant(),
                    row.getString("password_hash") != null, row.getString("google_id"), logins, mails);
        }).optional();
    }
}
