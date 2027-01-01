package de.anashabib.lyricsync.catalog;

import com.jayway.jsonpath.JsonPath;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** From the admin's request to what learners see. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class CategoriesApiTest {

    private static final String ADMIN = "/api/admin/categories";
    private static final String PUBLIC = "/api/categories";

    @Autowired MockMvc mockMvc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired JdbcTemplate jdbc;

    private UUID artist;

    @BeforeEach
    void noCategories() {
        jdbc.update("DELETE FROM catalog.category");
        artist = artists.save(new Artist(null, "artist " + UUID.randomUUID())).id();
    }

    @Test
    void aCategoryIsListedFromThreePublishedSongsOn() throws Exception {
        String sleep = create("Before sleep");
        assign(published(), sleep);
        assign(published(), sleep);
        assign(songs.save(TestSongs.readyForReview(artist, "hidden " + UUID.randomUUID(), CefrLevel.A1)), sleep);

        mockMvc.perform(get(PUBLIC)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get(ADMIN))
                .andExpect(jsonPath("$[0].songs").value(3))
                .andExpect(jsonPath("$[0].published").value(2))
                .andExpect(jsonPath("$[0].listed").value(false));

        assign(published(), sleep);

        mockMvc.perform(get(PUBLIC))
                .andExpect(header().string("Cache-Tag", "library"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].slug").value("before-sleep"))
                .andExpect(jsonPath("$[0].name").value("Before sleep"))
                .andExpect(jsonPath("$[0].songs").value(3));
        mockMvc.perform(get(ADMIN)).andExpect(jsonPath("$[0].listed").value(true));
    }

    @Test
    void aSongShowsItsCategoryAndOneSongIsEnoughToOpenIt() throws Exception {
        Song song = published();
        mockMvc.perform(get(page(song))).andExpect(jsonPath("$.categories", hasSize(0))); // now it is in our memory

        assign(song, create("On the way"));

        mockMvc.perform(get(page(song)))
                .andExpect(jsonPath("$.categories[0].slug").value("on-the-way"))
                .andExpect(jsonPath("$.categories[0].name").value("On the way"));
        mockMvc.perform(get(PUBLIC + "/on-the-way"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("On the way"))
                .andExpect(jsonPath("$.songs.totalItems").value(1))
                .andExpect(jsonPath("$.songs.items[0].slug").value(song.slug().value()));
    }

    @Test
    void theNewestSongOfACategoryComesFirst() throws Exception {
        String sleep = create("Before sleep");
        Song older = published();
        Song newer = published();
        jdbc.update("UPDATE catalog.song SET first_published_at = now() - interval '2 days' WHERE id = ?", older.id());
        jdbc.update("UPDATE catalog.song SET first_published_at = now() WHERE id = ?", newer.id());
        assign(newer, sleep);
        assign(older, sleep);

        mockMvc.perform(get(PUBLIC + "/before-sleep"))
                .andExpect(jsonPath("$.songs.items[*].slug", contains(newer.slug().value(), older.slug().value())));
    }

    @Test
    void aNewNameKeepsTheAddress() throws Exception {
        String sleep = create("Before sleep");

        mockMvc.perform(put(ADMIN + "/" + sleep).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \" Quiet evening \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Quiet evening"))
                .andExpect(jsonPath("$.slug").value("before-sleep"));
        // the old name is free again, its address isn't
        name("Before sleep").andExpect(status().isCreated()).andExpect(jsonPath("$.slug").value("before-sleep-2"));
    }

    @Test
    void twoCategoriesCannotHaveTheSameName() throws Exception {
        create("Before sleep");
        String way = create("On the way");

        name("before SLEEP").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("There is already a category called \"Before sleep\""));
        mockMvc.perform(put(ADMIN + "/" + way).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Before sleep\"}"))
                .andExpect(status().isConflict());
        // only other capitals, and it is the same category
        mockMvc.perform(put(ADMIN + "/" + way).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"On The Way\"}"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "!?", "This name is a bit longer than it may be."})
    void refusesAUselessName(String name) throws Exception {
        name(name).andExpect(status().isBadRequest());
    }

    @Test
    void aSongHasThreeCategoriesAtMost() throws Exception {
        Song song = published();
        String[] four = {create("One"), create("Two"), create("Three"), create("Four")};

        putInto(song, four).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A song can have at most 3 categories"));
        putInto(song, four[0], four[1], four[2]).andExpect(status().isOk());
        putInto(song, four[3]).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", contains("Four")));
        mockMvc.perform(get("/api/admin/songs/" + song.id() + "/categories")).andExpect(jsonPath("$[*].name", contains("Four")));
        putInto(song).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void whatDoesNotExistIsSaidClearly() throws Exception {
        putInto(published(), UUID.randomUUID().toString()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("No category with id")));
        mockMvc.perform(get("/api/admin/songs/" + UUID.randomUUID() + "/categories")).andExpect(status().isNotFound());
        mockMvc.perform(get(PUBLIC + "/no-such-category")).andExpect(status().isNotFound())
                .andExpect(header().string("Cache-Control", "no-store"));
        mockMvc.perform(get(PUBLIC + "/NOT_A_SLUG")).andExpect(status().isNotFound());
    }

    @Test
    void deletingACategoryKeepsItsSongs() throws Exception {
        Song song = published();
        String sleep = create("Before sleep");
        assign(song, sleep);
        mockMvc.perform(get(page(song))).andExpect(jsonPath("$.categories", hasSize(1)));

        mockMvc.perform(delete(ADMIN + "/" + sleep)).andExpect(status().isNoContent());

        mockMvc.perform(get(page(song))).andExpect(status().isOk()).andExpect(jsonPath("$.categories", hasSize(0)));
        mockMvc.perform(get(PUBLIC + "/before-sleep")).andExpect(status().isNotFound());
    }

    private Song published() {
        return songs.save(TestSongs.published(artist, "Lied " + UUID.randomUUID(), CefrLevel.A2));
    }

    private static String page(Song song) {
        return "/api/songs/" + song.slug().value();
    }

    private String create(String name) throws Exception {
        return JsonPath.read(name(name).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions name(String name) throws Exception {
        return mockMvc.perform(post(ADMIN).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"" + name + "\"}"));
    }

    private void assign(Song song, String category) throws Exception {
        putInto(song, category).andExpect(status().isOk());
    }

    private ResultActions putInto(Song song, String... categories) throws Exception {
        String ids = Arrays.stream(categories).map(id -> "\"" + id + "\"").collect(Collectors.joining(","));
        return mockMvc.perform(put("/api/admin/songs/" + song.id() + "/categories")
                .contentType(MediaType.APPLICATION_JSON).content("{\"categoryIds\": [" + ids + "]}"));
    }
}
