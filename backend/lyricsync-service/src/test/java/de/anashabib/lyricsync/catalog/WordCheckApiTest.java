package de.anashabib.lyricsync.catalog;

import com.jayway.jsonpath.JsonPath;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The admin checks the words of a song: what is missing, what is wrong, and which meaning fits here. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class WordCheckApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired TokenRepositoryPort tokens;

    private String tag;
    private Song song;
    private UUID heuen;
    private UUID heute;
    private UUID bringen;

    /** Line 0: "Heut bringt an Xaver"; line 1: "heut an". bringt … an is one verb. */
    @BeforeEach
    void aSongWithAWrongAndAnUnknownWord() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        song = songs.save(TestSongs.readyForReview(artists.save(new Artist(null, "Chor " + tag)).id(), "Lied " + tag, CefrLevel.A2));
        heuen = entry("heuen" + tag, "VERB", null, "to make hay");
        heute = entry("heute" + tag, "ADVERB", null, "today", "nowadays");
        bringen = entry("anbringen" + tag, "VERB", null, "to fix", "to install", "to put forward", "to bring along");
        analyse();
    }

    @Test
    void theAdminIsWarnedAboutWordsWithoutAMeaningAndCantPublishYet() throws Exception {
        mockMvc.perform(get(admin())).andExpect(jsonPath("$.wordsWithoutMeaning").value(contains("Xaver", "an")));
        words("?status=UNMATCHED").andExpect(jsonPath("$.lines[*].words[*].text").value(contains("Xaver", "an")))
                .andExpect(jsonPath("$.lines[0].text").value("Erste Zeile"));
        words("").andExpect(jsonPath("$.lines[0].words.length()").value(4)); // wrongly linked words can be found too

        mockMvc.perform(post(admin() + "/publish")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Xaver, an")));

        correct(token(0, 3), "{\"withoutEntry\": true}").andExpect(status().isOk());
        correct(token(1, 1), "{\"withoutEntry\": true}");
        mockMvc.perform(get(admin())).andExpect(jsonPath("$.wordsWithoutMeaning").isEmpty());
        mockMvc.perform(post(admin() + "/publish")).andExpect(status().isOk());
    }

    @Test
    void aWrongLinkIsCorrectedInTheWholeSongAndAnAnalysisKeepsIt() throws Exception {
        correct(token(0, 0), "{\"entryId\": \"" + heute + "\", \"wholeSong\": true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].words[0].lemma").value("heute" + tag))
                .andExpect(jsonPath("$.lines[0].words[0].corrected").value(true))
                .andExpect(jsonPath("$.lines[1].words[0].meanings").value(contains("today", "nowadays")));

        analyse(); // finds heuen again

        words("").andExpect(jsonPath("$.lines[*].words[0].entryId").value(contains(heute.toString(), heute.toString())));
    }

    @Test
    void theChosenMeaningsAreForThisLineOnly() throws Exception {
        correct(token(0, 0), "{\"entryId\": \"" + heute + "\", \"wholeSong\": true}");

        correct(token(1, 0), "{\"entryId\": \"" + heute + "\", \"meanings\": [\"nowadays\"]}").andExpect(status().isOk());

        words("").andExpect(jsonPath("$.lines[0].words[0].meanings").value(contains("today", "nowadays")))
                .andExpect(jsonPath("$.lines[1].words[0].meanings").value(contains("nowadays")));
    }

    @Test
    void bothHalvesOfASplitVerbShowTheFourthMeaningFirstInTheLibrary() throws Exception {
        correct(token(0, 1), "{\"entryId\": \"" + bringen + "\", \"meanings\": [\"to bring along\", \"to fix\"], \"wholeSong\": true}")
                .andExpect(status().isOk());
        jdbc.update("UPDATE catalog.song SET status = 'PUBLISHED', published_at = now() WHERE id = ?", song.id());

        mockMvc.perform(get("/api/songs/" + song.slug().value())).andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].tokens[1].meanings").value(contains("to bring along", "to fix")))
                .andExpect(jsonPath("$.lines[0].tokens[2].meanings").value(contains("to bring along", "to fix")))
                .andExpect(jsonPath("$.lines[0].tokens[2].separableLemma").value("anbringen" + tag));
        // the "an" of the second line stands alone
        words("?status=UNMATCHED").andExpect(jsonPath("$.lines[*].words[*].text").value(contains("Xaver", "an")));

        correct(token(0, 1), "{\"entryId\": \"" + bringen + "\"}"); // the library is in our memory now
        mockMvc.perform(get("/api/songs/" + song.slug().value()))
                .andExpect(jsonPath("$.lines[0].tokens[1].meanings").value(contains("to fix", "to install", "to put forward")));
    }

    @Test
    void theTranslationDecidesUntilTheAdminDoes() throws Exception {
        jdbc.update("UPDATE catalog.song_line SET contextual_translation = 'He brings along Xaver' WHERE song_id = ? AND line_index = 0", song.id());
        words("").andExpect(jsonPath("$.lines[0].words[1].meanings").value(contains("to bring along", "to fix", "to install")));

        correct(token(0, 1), "{\"entryId\": \"" + bringen + "\", \"meanings\": [\"to fix\"]}")
                .andExpect(jsonPath("$.lines[0].words[1].meanings").value(contains("to fix")));
    }

    @Test
    void theDictionaryShowsEveryMeaning() throws Exception {
        jdbc.update("INSERT INTO dictionary.dictionary_form (form, entry_id, tags) VALUES (?, ?, '{}')", "brachte" + tag, bringen);

        mockMvc.perform(get("/api/admin/dictionary").param("word", " BRACHTE" + tag)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(contains(bringen.toString())))
                .andExpect(jsonPath("$[0].meanings.length()").value(4));
        mockMvc.perform(get("/api/admin/dictionary").param("word", "nichts" + tag)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void impossibleCorrectionsChangeNothing() throws Exception {
        String heut = token(0, 0);
        correct(heut, "{}").andExpect(status().isBadRequest());
        correct(heut, "{\"entryId\": \"" + heute + "\", \"withoutEntry\": true}").andExpect(status().isBadRequest());
        correct(heut, "{\"entryId\": \"" + UUID.randomUUID() + "\"}").andExpect(status().isUnprocessableContent());
        correct(heut, "{\"entryId\": \"" + heute + "\", \"meanings\": [\"my own\"]}").andExpect(status().isUnprocessableContent());
        correct(heut, "{\"entryId\": \"" + heute + "\", \"meanings\": []}").andExpect(status().isUnprocessableContent());
        correct(heut, "{\"entryId\": \"" + heute + "\", \"meanings\": [\"today\", \"today\"]}").andExpect(status().isUnprocessableContent());
        correct(UUID.randomUUID().toString(), "{\"withoutEntry\": true}").andExpect(status().isNotFound());
        mockMvc.perform(post(admin() + "/analyze")).andExpect(status().isAccepted());
        correct(heut, "{\"withoutEntry\": true}").andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM catalog.word_correction WHERE line_id IN (SELECT id FROM catalog.song_line WHERE song_id = ?)
                """, Integer.class, song.id())).isZero();
    }

    private void analyse() {
        tokens.replace(song, new SongAnalysis(song.id(), UUID.randomUUID(), Map.of(
                0, List.of(word(0, "Heut", 0, "VERB", heuen), half(1, "bringt", 5, 2), half(2, "an", 12, 1), word(3, "Xaver", 15, "PROPN", null)),
                1, List.of(word(0, "heut", 0, "VERB", heuen), word(1, "an", 5, "ADP", null)))));
    }

    private static Token word(int index, String text, int start, String type, UUID entry) {
        return new Token(index, text, start, start + text.length(), text, type, Map.of(), null, null, entry);
    }

    private Token half(int index, String text, int start, int partner) {
        return new Token(index, text, start, start + text.length(), text, "VERB", Map.of(), partner, "anbringen" + tag, bringen);
    }

    private UUID entry(String lemma, String type, String gender, String... meanings) {
        return jdbc.queryForObject("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES (?, ?, ?, string_to_array(?, '|'), 'manual') RETURNING id
                """, UUID.class, lemma, type, gender, String.join("|", meanings));
    }

    private String token(int line, int word) throws Exception {
        return JsonPath.read(words("").andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.lines[" + line + "].words[" + word + "].id");
    }

    private String admin() {
        return "/api/admin/songs/" + song.id();
    }

    private ResultActions words(String query) throws Exception {
        return mockMvc.perform(get(admin() + "/tokens" + query)).andExpect(status().isOk());
    }

    private ResultActions correct(String token, String json) throws Exception {
        return mockMvc.perform(patch("/api/admin/tokens/" + token).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
