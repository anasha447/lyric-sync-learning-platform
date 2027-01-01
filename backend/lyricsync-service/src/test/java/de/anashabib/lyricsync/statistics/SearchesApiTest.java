package de.anashabib.lyricsync.statistics;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What people search for, from the message of a guest to the admin's list, with a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class SearchesApiTest {

    private static final String LIST = "/api/admin/statistics/searches";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CountSearchUseCase searches;

    private final LocalDate today = LocalDate.now(ZoneId.of("Europe/Berlin"));

    @BeforeEach
    void nothingYet() {
        jdbc.update("DELETE FROM statistics.searches");
    }

    @Test
    void theSameSearchAddsUp() throws Exception {
        search("Zauberwald").andExpect(status().isNoContent());
        search(" zauberwald! ").andExpect(status().isNoContent());
        search("anna@example.com").andExpect(status().isNoContent()); // accepted, but not kept

        assertThat(rows()).containsExactly("zauberwald 2");
    }

    @Test
    void searchesAtTheSameMomentAllCount() throws Exception {
        List<Callable<Integer>> many = IntStream.range(0, 20).<Callable<Integer>>mapToObj(i -> () ->
                search("zauberwald").andReturn().getResponse().getStatus()).toList();
        try (var threads = Executors.newFixedThreadPool(6)) {
            for (var answer : threads.invokeAll(many)) {
                assertThat(answer.get()).isEqualTo(204);
            }
        }

        assertThat(rows()).containsExactly("zauberwald 20");
    }

    @Test
    void onlyAShortText() throws Exception {
        search("").andExpect(status().isBadRequest());
        search("a".repeat(81)).andExpect(status().isBadRequest());

        assertThat(rows()).isEmpty();
    }

    @Test
    void theAdminSeesWhatIsSearchedAndWhatIsMissing() throws Exception {
        String title = "Traumlied" + UUID.randomUUID().toString().replaceAll("[^a-f]", "");
        searched(today, title.toLowerCase(), 3);
        searched(today.minusDays(29), "zauberwald", 2);
        searched(today.minusDays(30), "zauberwald", 5);
        searched(today, "nebelberg", 1);

        mockMvc.perform(get(LIST)).andExpect(status().isOk())
                .andExpect(jsonPath("$.searches[*].text").value(contains("zauberwald", title.toLowerCase(), "nebelberg")))
                .andExpect(jsonPath("$.searches[0].times").value(7))
                .andExpect(jsonPath("$.withoutSongs[*].text").value(contains("zauberwald", title.toLowerCase(), "nebelberg")));
        mockMvc.perform(get(LIST + "?period=LAST_30_DAYS")).andExpect(jsonPath("$.searches[1].times").value(2));
        mockMvc.perform(get(LIST + "?period=TODAY")).andExpect(jsonPath("$.searches[*].text").value(contains(title.toLowerCase(), "nebelberg")));

        publish(title);
        mockMvc.perform(get(LIST)).andExpect(jsonPath("$.searches[1].songs").value(1))
                .andExpect(jsonPath("$.withoutSongs[*].text").value(contains("zauberwald", "nebelberg"))); // not missing any more
    }

    @Test
    void afterTwelveMonthsTheTextsAreGone() {
        searched(today.minusMonths(12), "zauberwald", 1);
        searched(today.minusMonths(12).minusDays(1), "nebelberg", 1);

        searches.forgetOld();

        assertThat(rows()).containsExactly("zauberwald 1");
    }

    @Test
    void aFullDayTakesNoNewTexts() throws Exception {
        jdbc.update("INSERT INTO statistics.searches SELECT ?, 'text ' || i, 1 FROM generate_series(1, 5000) i", today);

        search("zauberwald").andExpect(status().isNoContent());
        search("text 7").andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM statistics.searches", Integer.class)).isEqualTo(5000);
        assertThat(jdbc.queryForObject("SELECT times FROM statistics.searches WHERE text = 'text 7'", Integer.class)).isEqualTo(2);
    }

    private ResultActions search(String text) throws Exception {
        return mockMvc.perform(post("/api/searches").header("Origin", TestLogin.OUR_SITE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"" + text + "\"}"));
    }

    private void searched(LocalDate day, String text, int times) {
        jdbc.update("INSERT INTO statistics.searches (day, text, times) VALUES (?, ?, ?)", day, text, times);
    }

    private List<String> rows() {
        return jdbc.queryForList("SELECT text || ' ' || times FROM statistics.searches ORDER BY text", String.class);
    }

    private void publish(String title) {
        UUID artist = UUID.randomUUID();
        UUID song = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Chor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, ?, ?, 'de', 'A1', 8000, 'PUBLISHED', 'own_recording', 'Silence.', ?, now())
                """, song, "test-" + song, title, artist, "audio/" + song + ".mp3");
    }
}
