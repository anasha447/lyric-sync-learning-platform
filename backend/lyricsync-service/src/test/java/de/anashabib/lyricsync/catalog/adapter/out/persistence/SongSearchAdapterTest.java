package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.ArtistMapper;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.SongMapper;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.search.SongSearch;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SongSearchAdapter.class, SongPersistenceAdapter.class, SongMapper.class,
        ArtistPersistenceAdapter.class, ArtistMapper.class})
@Testcontainers
class SongSearchAdapterTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired SongSearchAdapter search;
    @Autowired SongPersistenceAdapter songs;
    @Autowired ArtistPersistenceAdapter artists;
    @Autowired EntityManager jpa;

    @BeforeEach
    void someSongsInTheCatalog() {
        UUID traditional = artists.save(new Artist(null, "Traditional")).id();
        UUID schubert = artists.save(new Artist(null, "Franz Schubert")).id();
        songs.save(TestSongs.published(traditional, "Der Mond ist aufgegangen", CefrLevel.B1));
        songs.save(TestSongs.published(traditional, "Guter Mond", CefrLevel.A2));
        songs.save(TestSongs.published(traditional, "Mondlicht", CefrLevel.A2));
        songs.save(TestSongs.published(traditional, "Grüße für dich", CefrLevel.A1));
        songs.save(TestSongs.published(schubert, "Der Lindenbaum", CefrLevel.B1));
        songs.save(TestSongs.draft(traditional, TestSongs.draft().lines())); // "Das Model", not published
        jpa.flush(); // the search is plain SQL and sees only what is written
    }

    @Test
    void titlesThatStartWithTheTextComeFirst() {
        assertThat(titles("mond")).containsExactly("Mondlicht", "Der Mond ist aufgegangen", "Guter Mond");
    }

    @Test
    void findsTheArtistToo() {
        assertThat(titles("schubert")).containsExactly("Der Lindenbaum");
        assertThat(titles("lindenbaum franz")).containsExactly("Der Lindenbaum");
    }

    @Test
    void findsALevelAloneAndWithWords() {
        assertThat(titles("A2")).containsExactly("Guter Mond", "Mondlicht");
        assertThat(titles("mond b1")).containsExactly("Der Mond ist aufgegangen");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Grüße für", "gruesse fuer", "grusse fur", "GRÜSSE"})
    void umlautsAndCapitalsDoNotMatter(String typed) {
        assertThat(titles(typed)).containsExactly("Grüße für dich");
    }

    @Test
    void unpublishedSongsStayHidden() {
        assertThat(titles("model")).isEmpty();
        assertThat(similar("Das Modell")).doesNotContain("Das Model");
    }

    @Test
    void comesInPages() {
        SongPage<SongSummary> second = search.find(SongSearch.of("mond", null), 1, 2);

        assertThat(second.items()).extracting(SongSummary::title).containsExactly("Guter Mond");
        assertThat(second.totalItems()).isEqualTo(3);
        assertThat(search.find(SongSearch.of("mond", null), 9, 2).totalItems()).isEqualTo(3);
    }

    @ParameterizedTest
    @CsvSource({"linenbaum,Der Lindenbaum", "lindenbaun,Der Lindenbaum", "shubert,Der Lindenbaum", "schuber franc,Der Lindenbaum",
            "mont licht,Mondlicht", "gutter mond,Guter Mond", "aufgegagen,Der Mond ist aufgegangen", "grüse,Grüße für dich"})
    void aTypingMistakeStillLeadsToTheSong(String typed, String meant) {
        assertThat(similar(typed)).startsWith(meant);
    }

    @ParameterizedTest
    @ValueSource(strings = {"rammstein", "xyz", "helikopter", "99"})
    void somethingElseIsNotSimilar(String typed) {
        assertThat(similar(typed)).isEmpty();
    }

    private List<String> titles(String typed) {
        return search.find(SongSearch.of(typed, null), 0, 20).items().stream().map(SongSummary::title).toList();
    }

    private List<String> similar(String typed) {
        return search.similarTo(SongSearch.of(typed, null).text(), 6).stream().map(SongSummary::title).toList();
    }
}
