package de.anashabib.lyricsync.dictionary.adapter.in.job;

import de.anashabib.lyricsync.LyricsyncApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Starts the application the way the README's command does. */
@Testcontainers
class DictionaryImportJobTest {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Test
    void importsTheFileAndThenEndsTheApplication() throws Exception {
        try (ConfigurableApplicationContext context = runJobOn("src/test/resources/dictionary/wiktionary-sample.jsonl")) {
            // an open context keeps its threads, and the process would never end
            assertThat(context.isActive()).isFalse();
        }
        try (var connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var result = connection.createStatement().executeQuery("SELECT count(*) FROM dictionary.dictionary_entry")) {
            result.next();
            assertThat(result.getInt(1)).isPositive();
        }
        // RabbitMQ isn't running here: the news waits in the outbox, and the backend sends it later
        try (var connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var result = connection.createStatement().executeQuery("SELECT event_type FROM events.event_publication")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).endsWith("DictionaryImported");
        }
    }

    @Test
    void failsLoudlySoTheProcessEndsWithAnError() {
        assertThatThrownBy(() -> runJobOn("no-such-file.jsonl").close()).hasMessageContaining("no-such-file.jsonl");
    }

    private static ConfigurableApplicationContext runJobOn(String file) {
        return SpringApplication.run(LyricsyncApplication.class,
                "--app.dictionary.import-file=" + file,
                "--spring.main.web-application-type=none",
                "--spring.docker.compose.enabled=false",
                "--spring.datasource.url=" + postgres.getJdbcUrl(),
                "--spring.flyway.user=" + postgres.getUsername(),
                "--spring.flyway.password=" + postgres.getPassword());
    }
}
