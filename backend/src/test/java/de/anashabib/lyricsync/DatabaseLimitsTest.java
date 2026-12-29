package de.anashabib.lyricsync;

import com.zaxxer.hikari.HikariDataSource;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryStorePort;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** One slow query or a crowd of visitors must not use up the database. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseLimitsTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    HikariDataSource connections;

    @Autowired
    DictionaryStorePort dictionary;

    @Test
    void aQueryMayTakeTenSeconds() {
        assertThat(queryLimit()).isEqualTo("10s");
    }

    @Test
    void theNumberOfConnectionsIsFixed() {
        assertThat(connections.getMaximumPoolSize()).isEqualTo(10);
        assertThat(connections.getMinimumIdle()).isEqualTo(10);
    }

    @Test
    void theDictionaryImportMayTakeLongerButOnlyInItsOwnTransaction() {
        AtomicReference<String> duringTheImport = new AtomicReference<>();
        Stream<SourceWord> noWords = Stream.of("a word")
                .peek(word -> duringTheImport.set(queryLimit()))
                .flatMap(word -> Stream.empty());

        assertThatThrownBy(() -> dictionary.replaceImported(noWords)).hasMessageContaining("no German words");

        assertThat(duringTheImport).hasValue("0");
        assertThat(queryLimit()).isEqualTo("10s");
    }

    private String queryLimit() {
        return jdbc.queryForObject("SHOW statement_timeout", String.class);
    }
}
