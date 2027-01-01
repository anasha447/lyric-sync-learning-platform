package de.anashabib.lyricsync.learning;

import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The library with real listens, favourites and completions, which other modules than the catalog count. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SortedLibraryApiTest {

    private static final String NOT_COMPLETED = "/api/progress/songs/not-completed";

    @Autowired MockMvc mockMvc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired JdbcTemplate jdbc;
    @Autowired CacheManager caches;

    private final UUID anna = UUID.randomUUID();
    private String category; // only the songs of this test
    private UUID mond;
    private UUID wind;
    private UUID zug;

    @BeforeEach
    void threeSongs() {
        caches.getCacheNames().forEach(name -> caches.getCache(name).clear());
        jdbc.update("DELETE FROM statistics.song_listens");
        jdbc.update("DELETE FROM learning.favourite");
        category = "test-" + UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.category (slug, name) VALUES (?, ?)", category, category.substring(0, 20));
        UUID artist = artists.save(new Artist(null, "artist " + UUID.randomUUID())).id();
        mond = publish(artist, "Mond", 3);
        wind = publish(artist, "Wind", 2);
        zug = publish(artist, "Zug", 1);
    }

    @Test
    void sortsByTheListensOfTheLast30Days() throws Exception {
        listened(mond, 5, 1);
        listened(wind, 9, 0);
        listened(zug, 4, 0);
        listened(zug, 100, 31); // too long ago

        mockMvc.perform(get("/api/songs?sort=most-listened&category=" + category))
                .andExpect(jsonPath("$.items[*].id", contains(wind.toString(), mond.toString(), zug.toString())))
                .andExpect(jsonPath("$.orders", contains("latest", "most-listened", "shortest")));
    }

    @Test
    void sortsByFavourites() throws Exception {
        for (int learner = 0; learner < 5; learner++) {
            UUID account = UUID.randomUUID();
            favourite(account, mond);
            if (learner < 4) favourite(account, zug);
            if (learner < 3) favourite(account, wind);
        }

        mockMvc.perform(get("/api/songs?sort=most-favourited&category=" + category))
                .andExpect(jsonPath("$.items[*].id", contains(mond.toString(), zug.toString(), wind.toString())))
                .andExpect(jsonPath("$.orders", contains("latest", "most-favourited", "shortest")));
    }

    @Test
    void withoutNumbersOnlyTheOtherOrdersAreOffered() throws Exception {
        mockMvc.perform(get("/api/songs?category=" + category))
                .andExpect(jsonPath("$.items[*].id", contains(zug.toString(), wind.toString(), mond.toString())))
                .andExpect(jsonPath("$.orders", contains("latest", "shortest")));
    }

    @Test
    void leavesOutWhatThisLearnerHasCompleted() throws Exception {
        mockMvc.perform(post("/api/progress/songs/" + wind + "/complete").with(as(anna, "MEMBER"))).andExpect(status().is2xxSuccessful());

        mockMvc.perform(get(NOT_COMPLETED + "?category=" + category).with(as(anna, "MEMBER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.items[*].id", contains(zug.toString(), mond.toString())))
                .andExpect(jsonPath("$.totalItems").value(2));
        // somebody else still has all of them
        mockMvc.perform(get(NOT_COMPLETED + "?category=" + category).with(as(UUID.randomUUID(), "MEMBER")))
                .andExpect(jsonPath("$.totalItems").value(3));
    }

    @Test
    void notCompletedCanBeSortedAndFilteredToo() throws Exception {
        mockMvc.perform(get(NOT_COMPLETED + "?level=A2&sort=shortest&category=" + category).with(as(anna, "MEMBER")))
                .andExpect(jsonPath("$.items[*].id", contains(mond.toString(), wind.toString(), zug.toString())));
        mockMvc.perform(get(NOT_COMPLETED + "?level=B2&category=" + category).with(as(anna, "MEMBER"))).andExpect(jsonPath("$.totalItems").value(0));

        for (String wrong : new String[]{"level=C1", "sort=title", "category=No!", "page=-1"}) {
            mockMvc.perform(get(NOT_COMPLETED + "?" + wrong).with(as(anna, "MEMBER"))).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get(NOT_COMPLETED)).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyTheAdminSortsByTitle() throws Exception {
        UUID artist = artists.save(new Artist(null, "artist " + UUID.randomUUID())).id();
        publish(artist, "Äaa", 0);

        mockMvc.perform(get("/api/admin/songs?sort=title").with(as(anna, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title", startsWith("Äaa")));
        mockMvc.perform(get("/api/admin/songs?sort=length").with(as(anna, "ADMIN"))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/songs?sort=title")).andExpect(status().isBadRequest());
    }

    private UUID publish(UUID artist, String title, int daysAgo) {
        UUID id = songs.save(TestSongs.published(artist, title + " " + UUID.randomUUID(), CefrLevel.A2)).id();
        // the older, the shorter
        jdbc.update("UPDATE catalog.song SET first_published_at = now() - make_interval(days => ?), duration_ms = ? WHERE id = ?",
                daysAgo, 100_000 - daysAgo * 10_000, id);
        jdbc.update("INSERT INTO catalog.song_category SELECT ?, id FROM catalog.category WHERE slug = ?", id, category);
        return id;
    }

    private void listened(UUID song, int times, int daysAgo) {
        jdbc.update("INSERT INTO statistics.song_listens (day, song_id, listens, full_listens) VALUES ((now() AT TIME ZONE 'Europe/Berlin')::date - ?, ?, ?, 0)",
                daysAgo, song, times);
    }

    private void favourite(UUID account, UUID song) throws Exception {
        mockMvc.perform(put("/api/favourites/" + song).with(as(account, "MEMBER"))).andExpect(status().isNoContent());
    }
}
