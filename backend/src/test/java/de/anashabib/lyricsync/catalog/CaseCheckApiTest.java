package de.anashabib.lyricsync.catalog;

import com.jayway.jsonpath.JsonPath;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rules prove a case, an admin confirms it, and only then a learner sees it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class CaseCheckApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired CaseRepositoryPort cases;

    private Song song;

    @BeforeEach
    void aPublishedSongWithTwoProvenCases() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        song = songs.save(TestSongs.readyForReview(artists.save(new Artist(null, "Chor " + tag)).id(), "Lied " + tag, CefrLevel.A2));
        jdbc.update("UPDATE catalog.song SET status = 'PUBLISHED', published_at = now() WHERE id = ?", song.id());
        analyse("Erste");
    }

    @Test
    void learnersSeeACaseOnlyAfterItIsConfirmed() throws Exception {
        inTheLibrary().andExpect(jsonPath("$.lines[*].cases[*]").isEmpty()); // and now it's in our memory
        list().andExpect(jsonPath("$.open").value(2)).andExpect(jsonPath("$.lines[0].groups[0].found").value("AKKUSATIV"));

        decide(id(0), "AKKUSATIV").andExpect(status().isOk()).andExpect(jsonPath("$.open").value(1));

        inTheLibrary().andExpect(jsonPath("$.lines[0].cases.length()").value(1))
                .andExpect(jsonPath("$.lines[0].cases[0].start").value(0))
                .andExpect(jsonPath("$.lines[0].cases[0].end").value(5))
                .andExpect(jsonPath("$.lines[0].cases[0].wordCase").value("AKKUSATIV"))
                .andExpect(jsonPath("$.lines[0].cases[0].explanation").value("Erste + Akkusativ"))
                .andExpect(jsonPath("$.lines[1].cases").isEmpty());
    }

    @Test
    void aDecisionSurvivesConfirmingTheRestAndANewAnalysis() throws Exception {
        decide(id(0), "NONE").andExpect(status().isOk());
        mockMvc.perform(post(admin() + "/cases/confirm?unchecked=true")).andExpect(status().isOk()).andExpect(jsonPath("$.open").value(0));

        analyse("Erste");

        list().andExpect(jsonPath("$.lines[*].groups[*].decision").value(contains("NONE", "DATIV")));
        inTheLibrary().andExpect(jsonPath("$.lines[0].cases").isEmpty())
                .andExpect(jsonPath("$.lines[1].cases[0].wordCase").value("DATIV"));
    }

    @Test
    void aDecisionAboutOtherWordsDoesNotCount() throws Exception {
        decide(id(0), "NONE");

        analyse("Erste Zeile"); // the group is longer now

        list().andExpect(jsonPath("$.open").value(2));
        mockMvc.perform(post(admin() + "/cases/confirm?unchecked=true")).andExpect(jsonPath("$.open").value(0));
        list().andExpect(jsonPath("$.lines[0].groups[0].decision").value("AKKUSATIV"));
    }

    @Test
    void confirmingAllLeavesOutWhatTheAiSeesDifferently() throws Exception {
        mockMvc.perform(post(admin() + "/cases/confirm")).andExpect(jsonPath("$.open").value(2)); // it wasn't asked
        jdbc.update("UPDATE catalog.case_group SET second_opinion = 'AKKUSATIV' WHERE line_id IN (SELECT id FROM catalog.song_line WHERE song_id = ?)", song.id());

        mockMvc.perform(post(admin() + "/cases/confirm?unchecked=true")).andExpect(jsonPath("$.open").value(1));

        list().andExpect(jsonPath("$.lines[0].groups[0].decision").value("AKKUSATIV"))
                .andExpect(jsonPath("$.lines[1].groups[0].found").value("DATIV"))
                .andExpect(jsonPath("$.lines[1].groups[0].secondOpinion").value("AKKUSATIV"))
                .andExpect(jsonPath("$.lines[1].groups[0].decision").isEmpty());
    }

    @Test
    void impossibleRequestsAreRefused() throws Exception {
        String known = id(0);
        decide(known, "GENITIV").andExpect(status().isBadRequest());
        decide(UUID.randomUUID().toString(), "NONE").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/songs/" + UUID.randomUUID() + "/cases")).andExpect(status().isNotFound());

        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", song.id());
        mockMvc.perform(post(admin() + "/analyze")).andExpect(status().isAccepted());
        decide(known, "NONE").andExpect(status().isConflict());
        mockMvc.perform(post(admin() + "/cases/confirm")).andExpect(status().isConflict());
    }

    private void analyse(String firstGroup) {
        String second = song.lines().get(1).rawText().split(" ")[0];
        cases.replace(song, new SongAnalysis(song.id(), UUID.randomUUID(), Map.of(), Map.of(
                0, List.of(new CaseGroup(0, firstGroup.length(), firstGroup, GrammarCase.AKKUSATIV, CaseRule.PREPOSITION, "Erste")),
                1, List.of(new CaseGroup(0, second.length(), second, GrammarCase.DATIV, CaseRule.FORM, second)))));
    }

    private String admin() {
        return "/api/admin/songs/" + song.id();
    }

    private String id(int line) throws Exception {
        return JsonPath.read(list().andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.lines[" + line + "].groups[0].id");
    }

    private ResultActions list() throws Exception {
        return mockMvc.perform(get(admin() + "/cases")).andExpect(status().isOk());
    }

    private ResultActions inTheLibrary() throws Exception {
        return mockMvc.perform(get("/api/songs/" + song.slug().value())).andExpect(status().isOk());
    }

    private ResultActions decide(String id, String decision) throws Exception {
        return mockMvc.perform(put("/api/admin/cases/" + id + "/decision").contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\": \"" + decision + "\"}"));
    }
}
