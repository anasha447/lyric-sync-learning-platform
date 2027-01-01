package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.ArtistMapper;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.SongMapper;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.*;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PublishedSongQueryAdapter.class, SongPersistenceAdapter.class, SongMapper.class,
        ArtistPersistenceAdapter.class, ArtistMapper.class})
@Testcontainers
class PublishedSongQueryAdapterTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired PublishedSongQueryAdapter query;
    @Autowired SongPersistenceAdapter songs;
    @Autowired ArtistPersistenceAdapter artists;

    @Autowired EntityManager jpa;
    @Autowired JdbcTemplate jdbc;

    private UUID traditional;

    @BeforeEach
    void someSongsInTheCatalog() {
        traditional = artists.save(new Artist(null, "Traditional")).id();
        songs.save(TestSongs.published(traditional, "Hänschen klein", CefrLevel.A1));
        songs.save(TestSongs.published(traditional, "Alle meine Entchen", CefrLevel.A1));
        songs.save(TestSongs.published(traditional, "Die Gedanken sind frei", CefrLevel.B1));
        songs.save(TestSongs.draft(traditional, TestSongs.draft().lines())); // "Das Model", not published
        jpa.flush(); // the list is plain SQL and sees only what is written
        firstSeen("alle-meine-entchen", 3);
        firstSeen("die-gedanken-sind-frei", 2);
        firstSeen("haenschen-klein", 1);
    }

    @Test
    void listsOnlyPublishedSongsTheNewestFirst() {
        SongPage<SongSummary> page = find(null, null, SongOrder.LATEST);

        assertThat(page.items()).extracting(SongSummary::title)
                .containsExactly("Hänschen klein", "Die Gedanken sind frei", "Alle meine Entchen");
        assertThat(page.items().getFirst().artistName()).isEqualTo("Traditional");
        assertThat(page.totalItems()).isEqualTo(3);
    }

    @Test
    void filtersByLevel() {
        assertThat(find(CefrLevel.A1, null, SongOrder.LATEST).items()).extracting(SongSummary::slug)
                .containsExactly("haenschen-klein", "alle-meine-entchen");
        assertThat(find(CefrLevel.B2, null, SongOrder.LATEST).items()).isEmpty();
    }

    @Test
    void filtersByCategoryTogetherWithTheLevel() {
        jdbc.update("INSERT INTO catalog.category (slug, name) VALUES ('before-sleep', 'Before sleep')");
        jdbc.update("""
                INSERT INTO catalog.song_category (song_id, category_id)
                SELECT s.id, c.id FROM catalog.song s, catalog.category c WHERE s.slug IN ('haenschen-klein', 'die-gedanken-sind-frei')""");

        assertThat(find(null, "before-sleep", SongOrder.LATEST).totalItems()).isEqualTo(2);
        assertThat(find(CefrLevel.B1, "before-sleep", SongOrder.LATEST).items()).extracting(SongSummary::slug).containsExactly("die-gedanken-sind-frei");
        assertThat(find(null, "no-such-category", SongOrder.LATEST).items()).isEmpty();
    }

    @Test
    void sortsByLength() {
        jdbc.update("UPDATE catalog.song SET duration_ms = 120000 WHERE slug = 'haenschen-klein'");
        jdbc.update("UPDATE catalog.song SET duration_ms = 90000 WHERE slug = 'die-gedanken-sind-frei'");

        assertThat(find(null, null, SongOrder.SHORTEST).items()).extracting(SongSummary::slug)
                .containsExactly("alle-meine-entchen", "die-gedanken-sind-frei", "haenschen-klein");
    }

    @Test
    void sortsByANumberAndPutsSongsWithoutOneLast() {
        Map<UUID, Long> scores = Map.of(idOf("alle-meine-entchen"), 2L, idOf("die-gedanken-sind-frei"), 9L);

        assertThat(query.findPublished(new LibraryFilter(null, null, SongOrder.MOST_LISTENED), scores, 0, 20).items())
                .extracting(SongSummary::slug).containsExactly("die-gedanken-sind-frei", "alle-meine-entchen", "haenschen-klein");
    }

    @Test
    void leavesSongsOut() {
        LibraryFilter filter = new LibraryFilter(CefrLevel.A1, null, SongOrder.LATEST, Set.of(idOf("haenschen-klein")));

        SongPage<SongSummary> page = query.findPublished(filter, Map.of(), 0, 20);

        assertThat(page.items()).extracting(SongSummary::slug).containsExactly("alle-meine-entchen");
        assertThat(page.totalItems()).isEqualTo(1);
    }

    @Test
    void aSongThatWasOfflineIsNotNewAgain() {
        Song song = songs.findById(idOf("alle-meine-entchen")).orElseThrow();
        songs.save(song.unpublish());
        jpa.flush();
        jpa.clear();
        songs.save(songs.findById(song.id()).orElseThrow().publish(Instant.now(), List.of()));
        jpa.flush();

        assertThat(find(null, null, SongOrder.LATEST).items()).extracting(SongSummary::slug).last().isEqualTo("alle-meine-entchen");
    }

    @Test
    void pagesThroughTheList() {
        SongPage<SongSummary> second = query.findPublished(new LibraryFilter(null, null, SongOrder.LATEST), Map.of(), 1, 2);

        assertThat(second.items()).extracting(SongSummary::title).containsExactly("Alle meine Entchen");
        assertThat(second.totalItems()).isEqualTo(3);
        assertThat(second.totalPages()).isEqualTo(2);
    }

    private SongPage<SongSummary> find(CefrLevel level, String category, SongOrder order) {
        return query.findPublished(new LibraryFilter(level, category == null ? null : new Slug(category), order), Map.of(), 0, 20);
    }

    private UUID idOf(String slug) {
        return jdbc.queryForObject("SELECT id FROM catalog.song WHERE slug = ?", UUID.class, slug);
    }

    @Test
    void findsAPublishedSongWithItsArtistAndLines() {
        var found = query.findPublishedBySlug(new Slug("haenschen-klein")).orElseThrow();

        assertThat(found.artistName()).isEqualTo("Traditional");
        assertThat(found.song().lines()).hasSize(2);
    }

    @Test
    void aDraftIsNotFoundEvenWithItsSlug() {
        assertThat(query.findPublishedBySlug(new Slug("das-model"))).isEmpty();
    }

    private void firstSeen(String slug, int daysAgo) {
        jdbc.update("UPDATE catalog.song SET first_published_at = now() - make_interval(days => ?) WHERE slug = ?", daysAgo, slug);
    }
}
