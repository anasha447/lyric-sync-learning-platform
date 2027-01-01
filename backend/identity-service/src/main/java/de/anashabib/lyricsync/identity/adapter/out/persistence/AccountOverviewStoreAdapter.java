package de.anashabib.lyricsync.identity.adapter.out.persistence;

import de.anashabib.lyricsync.identity.application.port.out.AccountOverviewStore;
import de.anashabib.lyricsync.identity.domain.model.AccountOverview;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import de.anashabib.lyricsync.identity.domain.model.enums.SignInMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class AccountOverviewStoreAdapter implements AccountOverviewStore {

    // no hash and no Google id leave the database: only whether there is one
    private static final String OVERVIEW = """
            SELECT id, email, email_verified_at IS NOT NULL AS confirmed, role, created_at,
                   password_hash IS NOT NULL AS has_password, google_id IS NOT NULL AS has_google
            FROM identity.account
            """;

    private final JdbcClient jdbc;

    @Override
    public List<AccountOverview> list(String partOfEmail, long offset, int limit) {
        // strpos and not LIKE, where _ and % in an address would mean "anything"
        return jdbc.sql(OVERVIEW + "WHERE strpos(email, ?) > 0 ORDER BY created_at DESC, id LIMIT ? OFFSET ?")
                .params(partOfEmail, limit, offset).query(AccountOverviewStoreAdapter::overview).list();
    }

    @Override
    public long count(String partOfEmail) {
        return jdbc.sql("SELECT count(*) FROM identity.account WHERE strpos(email, ?) > 0").param(partOfEmail).query(Long.class).single();
    }

    @Override
    public long countSince(Instant time) {
        return jdbc.sql("SELECT count(*) FROM identity.account WHERE created_at >= ?").param(Timestamp.from(time)).query(Long.class).single();
    }

    @Override
    public Optional<AccountOverview> find(UUID id) {
        return jdbc.sql(OVERVIEW + "WHERE id = ?").param(id).query(AccountOverviewStoreAdapter::overview).optional();
    }

    private static AccountOverview overview(ResultSet row, int number) throws SQLException {
        Set<SignInMethod> methods = EnumSet.noneOf(SignInMethod.class);
        if (row.getBoolean("has_password")) {
            methods.add(SignInMethod.PASSWORD);
        }
        if (row.getBoolean("has_google")) {
            methods.add(SignInMethod.GOOGLE);
        }
        return new AccountOverview(row.getObject("id", UUID.class), row.getString("email"), row.getBoolean("confirmed"),
                Role.valueOf(row.getString("role")), methods, row.getTimestamp("created_at").toInstant());
    }
}
