package de.anashabib.lyricsync;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What the running app may do in the database: work with rows, and nothing else. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseRightsTest {

    private static final String INSUFFICIENT_PRIVILEGE = "42501";

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void theAppIsNotTheOwnerAndHasNoSpecialRights() {
        assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("lyricsync_app");
        assertThat(jdbc.queryForObject("""
                SELECT rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication OR rolbypassrls
                FROM pg_roles WHERE rolname = current_user
                """, Boolean.class)).isFalse();
    }

    @Test
    void theAppMayReadAndWriteRowsInEveryTableOfItsSchemas() {
        List<String> withoutRights = jdbc.queryForList("""
                SELECT schemaname || '.' || tablename FROM pg_tables
                WHERE schemaname IN ('catalog', 'dictionary', 'learning', 'statistics', 'events')
                  AND NOT (has_table_privilege(format('%I.%I', schemaname, tablename), 'SELECT')
                       AND has_table_privilege(format('%I.%I', schemaname, tablename), 'INSERT')
                       AND has_table_privilege(format('%I.%I', schemaname, tablename), 'UPDATE')
                       AND has_table_privilege(format('%I.%I', schemaname, tablename), 'DELETE'))
                """, String.class);

        assertThat(withoutRights).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DROP TABLE catalog.token",
            "TRUNCATE catalog.token",
            "ALTER TABLE catalog.song ADD COLUMN extra TEXT",
            "CREATE TABLE catalog.extra (id INT)",
            "CREATE TABLE public.extra (id INT)",
            "CREATE ROLE intruder",
            "DELETE FROM public.flyway_schema_history",
    })
    void theAppMayNotChangeTheDatabaseItself(String statement) {
        assertThatThrownBy(() -> jdbc.execute(statement))
                .rootCause()
                .isInstanceOfSatisfying(SQLException.class,
                        e -> assertThat(e.getSQLState()).isEqualTo(INSUFFICIENT_PRIVILEGE));
    }
}
