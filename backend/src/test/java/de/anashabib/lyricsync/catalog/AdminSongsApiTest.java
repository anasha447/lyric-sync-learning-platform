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
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Everything an admin can correct, from the request to the database and the library. */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class AdminSongsApiTest {

    @TempDir
    static Path storage;

    @DynamicPropertySource
    static void storeFilesInATempDir(DynamicPropertyRegistry registry) {
        registry.add("app.storage.audio-root", storage::toString);
    }

    @Autowired MockMvc mockMvc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired JdbcTemplate jdbc;

    private String name;
    private Song song;
    private String admin;
    private String library;

    @BeforeEach
    void aSongToCorrect() {
        name = "Lied " + UUID.randomUUID();
        song = songs.save(TestSongs.readyForReview(artists.save(new Artist(null, "sänger " + name)).id(), name, CefrLevel.A2));
        admin = "/api/admin/songs/" + song.id();
        library = "/api/songs/" + song.slug().value();
    }

    @Test
    void theListShowsEverySongWithItsUnmatchedWords() throws Exception {
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, match_status)
                VALUES (gen_random_uuid(), ?, 0, 'Erste', 'erste', 'ADJ', '{}', 0, 5, 'UNMATCHED')""", song.lines().getFirst().id());
        jdbc.update("UPDATE catalog.song SET created_at = now() + interval '1 day' WHERE id = ?", song.id()); // the newest

        mockMvc.perform(get("/api/admin/songs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(song.id().toString()))
                .andExpect(jsonPath("$.items[0].status").value("READY_FOR_REVIEW"))
                .andExpect(jsonPath("$.items[0].artist").value("sänger " + name))
                .andExpect(jsonPath("$.items[0].level").value("A2"))
                .andExpect(jsonPath("$.items[0].unmatchedWords").value(1))
                .andExpect(jsonPath("$.items[0].coverUrl").isEmpty());
        mockMvc.perform(get("/api/admin/songs?page=1000")).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        mockMvc.perform(get("/api/admin/songs?page=-1")).andExpect(status().isBadRequest());
        jdbc.update("UPDATE catalog.song SET created_at = now() WHERE id = ?", song.id());
    }

    @Test
    void theDetailsOfAPublishedSongChangeInTheLibraryAtOnce(ApplicationEvents events) throws Exception {
        publish();
        mockMvc.perform(get(library)).andExpect(jsonPath("$.title").value(name)); // now in our memory

        send(patch(admin), "{\"title\": \" Neuer Titel \", \"artistName\": \"Sänger " + name + "\", \"level\": \"b1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artist").value("Sänger " + name))
                .andExpect(jsonPath("$.licenseNote").value("Public domain, Wikisource"));

        mockMvc.perform(get(library)).andExpect(status().isOk()) // the same address
                .andExpect(jsonPath("$.title").value("Neuer Titel"))
                .andExpect(jsonPath("$.level").value("B1"))
                .andExpect(jsonPath("$.artist").value("Sänger " + name));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM catalog.artist WHERE lower(name) = lower(?)", Integer.class, "Sänger " + name))
                .as("a better spelling is still the same artist").isEqualTo(1);
        assertThat(events.stream(SongCorrected.class)).containsExactly(new SongCorrected(song.id(), song.slug().value()));
    }

    @Test
    void wrongDetailsAreAllNamedAndNothingIsSaved() throws Exception {
        send(patch(admin), "{\"title\": \" \", \"level\": \"C9\", \"licenseType\": \"stolen\", \"licenseNote\": \"new\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors.length()").value(3));
        send(patch(admin), "{\"title\": \"" + "x".repeat(256) + "\"}").andExpect(status().isBadRequest());
        send(patch("/api/admin/songs/" + UUID.randomUUID()), "{}").andExpect(status().isNotFound());

        assertThat(songs.findById(song.id()).orElseThrow().licenseNote()).isEqualTo("Public domain, Wikisource");
    }

    @Test
    void newLyricsKeepTheLinesThatStayAndAreAnalysedAgain() throws Exception {
        UUID first = song.lines().get(0).id();
        UUID second = song.lines().get(1).id();
        translate(first, "First line").andExpect(status().isOk());

        // both old lines move: 0 becomes 1 while the old 1 is still there
        lyrics("[00:00.50]Ganz neu\n[00:02.00]Erste Zeile\n[00:07.00]Zweite Zeile")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PROCESSING"))
                .andExpect(jsonPath("$.lines[0].text").value("Ganz neu"))
                .andExpect(jsonPath("$.lines[1].id").value(first.toString()))
                .andExpect(jsonPath("$.lines[1].startMs").value(2_000))
                .andExpect(jsonPath("$.lines[1].translation").value("First line"))
                .andExpect(jsonPath("$.lines[2].id").value(second.toString()));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM catalog.song_line WHERE song_id = ?", Integer.class, song.id())).isEqualTo(3);
        lyrics("[00:01.00]Zu früh").andExpect(status().isConflict());
    }

    @Test
    void lyricsOfAPublishedSongStayUntilItIsOffline() throws Exception {
        publish();

        lyrics("[00:01.00]Neu").andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(containsString("PUBLISHED")));

        assertThat(songs.findById(song.id()).orElseThrow().lines()).hasSize(2);
    }

    @Test
    void brokenLyricsChangeNothing() throws Exception {
        lyrics("no times at all").andExpect(status().isUnprocessableContent());
        mockMvc.perform(multipart(HttpMethod.PUT, admin + "/lyrics").file(new MockMultipartFile("lrc", new byte[0])))
                .andExpect(status().isUnprocessableContent());

        assertThat(songs.findById(song.id()).orElseThrow().status().name()).isEqualTo("READY_FOR_REVIEW");
    }

    @Test
    void aTranslationIsCorrectedInTheLibrary() throws Exception {
        publish();
        mockMvc.perform(get(library));
        UUID line = song.lines().get(1).id();

        translate(line, " The second line ").andExpect(status().isOk());

        mockMvc.perform(get(library)).andExpect(jsonPath("$.lines[1].translation").value("The second line"));
        translate(line, " ").andExpect(status().isBadRequest());
        translate(UUID.randomUUID(), "nowhere").andExpect(status().isNotFound());
    }

    @Test
    void aCoverIsStoredShownReplacedAndRemoved() throws Exception {
        publish();
        String one = coverUrl(cover("\u0089PNG\r\n\u001a\n one " + name, "Painted with AI").andExpect(status().isOk())
                .andExpect(jsonPath("$.coverNote").value("Painted with AI")));
        assertThat(one).endsWith(".png");
        assertThat(fileOf(one)).exists();
        mockMvc.perform(get(library)).andExpect(jsonPath("$.coverUrl").value(one)).andExpect(jsonPath("$.coverNote").doesNotExist());
        assertThat(JsonPath.<List<String>>read(body(mockMvc.perform(get("/api/songs?level=A2"))), "$.items[*].coverUrl")).contains(one);

        String two = coverUrl(cover("\u00ff\u00d8\u00ff two " + name, null).andExpect(status().isOk()));
        assertThat(fileOf(one)).as("nobody uses it any more").doesNotExist();
        assertThat(fileOf(two)).exists();

        mockMvc.perform(delete(admin + "/cover")).andExpect(status().isOk()).andExpect(jsonPath("$.coverUrl").isEmpty());
        assertThat(fileOf(two)).doesNotExist();
        mockMvc.perform(get(library)).andExpect(jsonPath("$.coverUrl").isEmpty());
    }

    @Test
    void aSharedCoverStaysForTheOtherSong() throws Exception {
        Song other = songs.save(TestSongs.readyForReview(song.artistId(), name + " zwei", CefrLevel.A2));
        String picture = "\u0089PNG\r\n\u001a\n shared " + name;
        String url = coverUrl(cover(picture, null));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/songs/" + other.id() + "/cover").file(image(picture))).andExpect(status().isOk());

        mockMvc.perform(delete(admin + "/cover")).andExpect(status().isOk());

        assertThat(fileOf(url)).exists();
    }

    @Test
    void onlySmallPicturesBecomeCovers() throws Exception {
        cover("<svg onload='alert(1)'/>", null).andExpect(status().isUnprocessableContent());
        cover("\u00ff\u00d8\u00ff" + "x".repeat(2 * 1024 * 1024), null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].message").value("The cover is larger than 2 MB"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/songs/" + UUID.randomUUID() + "/cover").file(image("\u00ff\u00d8\u00ff ok")))
                .andExpect(status().isNotFound());
    }

    private void publish() {
        jdbc.update("UPDATE catalog.song SET status = 'PUBLISHED', published_at = now() WHERE id = ?", song.id());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions translate(UUID line, String translation) throws Exception {
        return send(patch(admin + "/lines/" + line), "{\"translation\": \"" + translation + "\"}");
    }

    private ResultActions lyrics(String lrc) throws Exception {
        return mockMvc.perform(multipart(HttpMethod.PUT, admin + "/lyrics").param("lrcText", lrc));
    }

    private ResultActions cover(String picture, String note) throws Exception {
        var request = multipart(HttpMethod.PUT, admin + "/cover").file(image(picture));
        if (note != null) {
            request.param("note", note);
        }
        return mockMvc.perform(request);
    }

    private static MockMultipartFile image(String content) {
        return new MockMultipartFile("image", "any.txt", "text/plain", content.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static String coverUrl(ResultActions answer) throws Exception {
        return JsonPath.read(body(answer), "$.coverUrl");
    }

    private static String body(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static Path fileOf(String url) {
        return storage.resolve(url.substring(url.indexOf("cover/")));
    }
}
