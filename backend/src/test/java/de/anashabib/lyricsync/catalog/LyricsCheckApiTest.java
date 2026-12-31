package de.anashabib.lyricsync.catalog;

import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.LyricsCheckRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.LyricsMark;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.LyricsCheckState;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The admin decides mark by mark; the lyrics change once, with the next analysis. Without a key for the AI. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class LyricsCheckApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired LyricsCheckRepositoryPort checks;
    @Autowired CheckLyricsUseCase lyrics;

    private Song song;
    private String first;
    private String second;

    @BeforeEach
    void aSongWithTwoMarks() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        song = songs.save(TestSongs.readyForReview(artists.save(new Artist(null, "Chor " + tag)).id(), "Lied " + tag, CefrLevel.A2));
        first = song.lines().get(0).rawText();
        second = song.lines().get(1).rawText();
        checks.replaceOpenMarks(song.id(), List.of(markOn(first), markOn(second)));
    }

    @Test
    void oneDecisionPerMarkAndOneAnalysisForAll() throws Exception {
        show().andExpect(jsonPath("$.open").value(2)).andExpect(jsonPath("$.state").isEmpty())
                .andExpect(jsonPath("$.marks[0].text").value(first))
                .andExpect(jsonPath("$.marks[0].lines[0].startMs").value(song.lines().get(0).startMs()))
                .andExpect(jsonPath("$.marks[0].suggestions[0]").value("Neue"));

        decide(id(0), "{\"decision\": \"ACCEPTED\", \"correction\": \" Neue \"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(1)).andExpect(jsonPath("$.marks[0].correction").value("Neue"));
        decide(id(1), "{\"decision\": \"IGNORED\"}").andExpect(jsonPath("$.open").value(0));
        assertThat(texts()).as("nothing has changed yet").startsWith(first, second);
        mockMvc.perform(post(admin() + "/publish")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Analyse the song again")));

        mockMvc.perform(post(admin() + "/analyze")).andExpect(status().isAccepted());

        assertThat(texts()).startsWith("Neue" + first.substring(first.indexOf(' ')), second);
        assertThat(songs.findById(song.id()).orElseThrow().lines().get(1).id()).as("still the same line").isEqualTo(song.lines().get(1).id());
        show().andExpect(jsonPath("$.marks.length()").value(1)).andExpect(jsonPath("$.marks[0].decision").value("IGNORED"));
        decide(id(0), "{\"decision\": \"IGNORED\"}").andExpect(status().isConflict()); // it's being analysed
    }

    @Test
    void theWholeLineCanBeTypedAndADecisionTakenBack() throws Exception {
        decide(id(0), "{\"decision\": \"ACCEPTED\", \"correction\": \"Ganz anders\", \"wholeLine\": true}").andExpect(status().isOk());
        decide(id(1), "{\"decision\": \"ACCEPTED\", \"correction\": \"x\"}");
        mockMvc.perform(delete("/api/admin/lyrics-marks/" + id(1) + "/decision")).andExpect(jsonPath("$.open").value(1));

        mockMvc.perform(post(admin() + "/analyze"));

        assertThat(texts()).startsWith("Ganz anders", second);
    }

    @Test
    void whatWasIgnoredIsNotShownAgain() throws Exception {
        decide(id(0), "{\"decision\": \"IGNORED\"}");

        checks.replaceOpenMarks(song.id(), List.of(markOn(first), markOn(second)));

        show().andExpect(jsonPath("$.marks.length()").value(2)).andExpect(jsonPath("$.open").value(1));
        mockMvc.perform(get("/api/admin/songs")).andExpect(jsonPath("$.items[?(@.id == '" + song.id() + "')].openMarks").value(1));
    }

    @Test
    void refusesWhatMakesNoSense() throws Exception {
        for (String body : List.of("{}", "{\"decision\": \"ACCEPTED\"}", "{\"decision\": \"ACCEPTED\", \"correction\": \" \"}",
                "{\"decision\": \"IGNORED\", \"correction\": \"x\"}", "{\"decision\": \"ACCEPTED\", \"correction\": \"a\\nb\"}")) {
            decide(id(0), body).andExpect(status().isBadRequest());
        }
        decide(UUID.randomUUID().toString(), "{\"decision\": \"IGNORED\"}").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/songs/" + UUID.randomUUID() + "/lyrics-check")).andExpect(status().isNotFound());
        mockMvc.perform(post(admin() + "/lyrics-check")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("isn't set up")));
    }

    @Test
    void aCheckIsTakenOnceAndGivenUpWhenItTakesTooLong() {
        UUID check = UUID.randomUUID();
        assertThat(checks.start(song.id(), check, Instant.now())).isTrue();
        assertThat(checks.start(song.id(), UUID.randomUUID(), Instant.now())).as("one at a time").isFalse();
        assertThat(checks.take(check)).isTrue();
        assertThat(checks.take(check)).as("the message came twice").isFalse();

        lyrics.giveUpOnChecksStartedBefore(Instant.now().minusSeconds(600));
        assertThat(checks.stateOf(song.id())).contains(LyricsCheckState.RUNNING);
        lyrics.giveUpOnChecksStartedBefore(Instant.now().plusSeconds(1));
        assertThat(checks.stateOf(song.id())).contains(LyricsCheckState.UNAVAILABLE);
        assertThat(checks.finish(check, LyricsCheckState.DONE)).as("too late").isFalse();
    }

    private static LyricsMark markOn(String line) {
        return LyricsMark.found(line, line.split(" ")[0], List.of("Neue"), "why").orElseThrow();
    }

    private String admin() {
        return "/api/admin/songs/" + song.id();
    }

    private ResultActions show() throws Exception {
        return mockMvc.perform(get(admin() + "/lyrics-check")).andExpect(status().isOk());
    }

    private String id(int mark) {
        return lyrics.check(song.id()).orElseThrow().marks().get(mark).id().toString();
    }

    private ResultActions decide(String mark, String body) throws Exception {
        return mockMvc.perform(put("/api/admin/lyrics-marks/" + mark + "/decision").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private List<String> texts() {
        return jdbc.queryForList("SELECT raw_text FROM catalog.song_line WHERE song_id = ? ORDER BY line_index", String.class, song.id());
    }
}
