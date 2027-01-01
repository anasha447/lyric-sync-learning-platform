package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.AccountStore;
import de.anashabib.lyricsync.identity.domain.model.Account;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class AccountStoreAdapter implements AccountStore {

    private final JdbcClient jdbc;

    @Override
    public boolean add(Account account) {
        return jdbc.sql("""
                        INSERT INTO identity.account (id, email, password_hash, google_id, role, email_verified_at, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING
                        """)
                .params(account.id(), account.email().value(), account.passwordHash(), account.googleId(), account.role().name(),
                        account.emailVerified() ? Timestamp.from(account.createdAt()) : null, Timestamp.from(account.createdAt()))
                .update() == 1;
    }

    @Override
    public Optional<Account> findByEmail(EmailAddress email) {
        return jdbc.sql("SELECT * FROM identity.account WHERE email = ?").param(email.value())
                .query(AccountStoreAdapter::account).optional();
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return jdbc.sql("SELECT * FROM identity.account WHERE id = ?").param(id)
                .query(AccountStoreAdapter::account).optional();
    }

    @Override
    public Optional<Account> findByGoogleId(String googleId) {
        return jdbc.sql("SELECT * FROM identity.account WHERE google_id = ?").param(googleId)
                .query(AccountStoreAdapter::account).optional();
    }

    @Override
    public boolean connectGoogle(UUID id, String googleId) {
        return jdbc.sql("""
                        UPDATE identity.account SET google_id = :google
                        WHERE id = :id AND NOT EXISTS (SELECT 1 FROM identity.account WHERE google_id = :google AND id <> :id)
                        """)
                .param("google", googleId).param("id", id).update() == 1;
    }

    @Override
    public void changePassword(UUID id, String passwordHash) {
        jdbc.sql("UPDATE identity.account SET password_hash = ? WHERE id = ?").params(passwordHash, id).update();
    }

    @Override
    public void confirmEmail(UUID id, Instant now) {
        jdbc.sql("UPDATE identity.account SET email_verified_at = COALESCE(email_verified_at, ?) WHERE id = ?")
                .params(Timestamp.from(now), id).update();
    }

    @Override
    public boolean delete(UUID id) {
        return jdbc.sql("DELETE FROM identity.account WHERE id = ?").param(id).update() == 1;
    }

    @Override
    public boolean changeRole(EmailAddress email, Role role) {
        return jdbc.sql("UPDATE identity.account SET role = ? WHERE email = ?").params(role.name(), email.value()).update() == 1;
    }

    private static Account account(ResultSet row, int number) throws SQLException {
        return new Account(row.getObject("id", UUID.class), new EmailAddress(row.getString("email")),
                row.getString("password_hash"), row.getString("google_id"), Role.valueOf(row.getString("role")),
                row.getTimestamp("email_verified_at") != null, row.getTimestamp("created_at").toInstant());
    }
}
