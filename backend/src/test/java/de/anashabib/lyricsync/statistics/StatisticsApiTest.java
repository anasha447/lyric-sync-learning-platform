package de.anashabib.lyricsync.statistics;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What the admin reads from the totals, with a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class StatisticsApiTest {

    private static final String STATISTICS = "/api/admin/statistics/";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    private final LocalDate today = LocalDate.now(ZoneId.of("Europe/Berlin"));
    private UUID loved;
    private UUID fresh;
    private UUID silent;

    @BeforeEach
    void songs() {
        jdbc.update("DELETE FROM statistics.song_listens");
        jdbc.update("DELETE FROM statistics.word_lookups");
        jdbc.update("DELETE FROM statistics.line_replays");
        loved = song("B loved", "PUBLISHED");
        fresh = song("C fresh", "PUBLISHED");
        silent = song("A silent", "PUBLISHED");
    }

    @Test
    void listensPerSongInThreePeriods() throws Exception {
        listens(loved, today, 1, 1);
        listens(loved, today.minusDays(29), 2, 0);
        listens(loved, today.minusDays(30), 3, 1);
        listens(fresh, today, 5, 5);

        show("songs").andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '%s')].today".formatted(loved)).value(1))
                .andExpect(jsonPath("$[?(@.id == '%s')].last30Days".formatted(loved)).value(3))
                .andExpect(jsonPath("$[?(@.id == '%s')].total".formatted(loved)).value(6))
                .andExpect(jsonPath("$[?(@.id == '%s')].fullShare".formatted(loved)).value(33))
                .andExpect(jsonPath("$[?(@.id == '%s')].total".formatted(silent)).value(0))
                .andExpect(jsonPath("$[?(@.id == '%s')].fullShare".formatted(silent)).value(0))
                .andExpect(jsonPath("$[*].title").value(containsInRelativeOrder("B loved", "C fresh", "A silent")));
        show("songs?sort=TODAY").andExpect(jsonPath("$[0].title").value("C fresh"));
        show("songs?sort=FULL_SHARE").andExpect(jsonPath("$[0].title").value("C fresh"));
        show("songs?sort=TITLE").andExpect(jsonPath("$[*].title").value(containsInRelativeOrder("A silent", "B loved", "C fresh")));
        show("songs?sort=WEATHER").andExpect(status().isBadRequest());
    }

    @Test
    void anOfflineSongIsShownOnlyIfItWasHeard() throws Exception {
        UUID heard = song("Heard before", "READY_FOR_REVIEW");
        UUID draft = song("Never online", "DRAFT");
        listens(heard, today, 1, 0);

        show("songs").andExpect(jsonPath("$[?(@.id == '%s')].published".formatted(heard)).value(false))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(draft.toString()))));
    }

    @Test
    void theMostLookedUpWordsOverAllSongs() throws Exception {
        UUID gehen = UUID.randomUUID();
        UUID haus = UUID.randomUUID();
        lookup(loved, today, gehen, "gehen", 2);
        lookup(fresh, today.minusDays(40), gehen, "gehen", 2);
        lookup(loved, today, haus, "Haus", 3);

        show("words").andExpect(jsonPath("$.words[*].word").value(contains("gehen", "Haus"))).andExpect(jsonPath("$.words[0].times").value(4));
        show("words?period=LAST_30_DAYS").andExpect(jsonPath("$.words[*].word").value(contains("Haus", "gehen")));
    }

    @Test
    void aWordWithoutAMeaningIsShownUntilAnAdminDecides() throws Exception {
        String one = word(line(loved, 0, "eins"), "Zauberwort", "UNMATCHED");
        word(line(fresh, 0, "eins"), "Zauberwort", "UNMATCHED");
        word(line(silent, 0, "eins"), "Xaver", "IGNORED");
        lookup(loved, today, null, "Zauberwort", 1);
        lookup(fresh, today, null, "Zauberwort", 4);
        lookup(silent, today, null, "Xaver", 9);

        show("words").andExpect(jsonPath("$.withoutMeaning[*].word").value(contains("Zauberwort")))
                .andExpect(jsonPath("$.withoutMeaning[0].times").value(5))
                .andExpect(jsonPath("$.withoutMeaning[0].songs[*].title").value(contains("C fresh", "B loved")))
                .andExpect(jsonPath("$.words").isEmpty());

        jdbc.update("UPDATE catalog.token SET match_status = 'IGNORED' WHERE id = ?::uuid", one);
        show("words").andExpect(jsonPath("$.withoutMeaning[0].songs[*].title").value(contains("C fresh")))
                .andExpect(jsonPath("$.withoutMeaning[0].times").value(4));
    }

    @Test
    void theMostReplayedLinesWithTheirText() throws Exception {
        UUID first = line(loved, 0, "Erste Zeile");
        UUID second = line(loved, 1, "Zweite Zeile");
        replay(loved, today, first, 1);
        replay(loved, today.minusDays(1), second, 4);
        replay(loved, today, UUID.randomUUID(), 50); // the lyrics were replaced

        show("songs/" + loved + "/lines").andExpect(jsonPath("$[*].text").value(contains("Zweite Zeile", "Erste Zeile")))
                .andExpect(jsonPath("$[0].replays").value(4)).andExpect(jsonPath("$[0].index").value(1));
        show("songs/" + loved + "/lines?period=TODAY").andExpect(jsonPath("$[*].text").value(contains("Erste Zeile")));
        line(silent, 0, "Nie gehört");
        show("songs/" + silent + "/lines").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        show("songs/" + UUID.randomUUID() + "/lines").andExpect(status().isNotFound());
    }

    private ResultActions show(String path) throws Exception {
        return mockMvc.perform(get(STATISTICS + path));
    }

    private void listens(UUID song, LocalDate day, int listens, int full) {
        jdbc.update("INSERT INTO statistics.song_listens (day, song_id, listens, full_listens) VALUES (?, ?, ?, ?)", day, song, listens, full);
    }

    private void lookup(UUID song, LocalDate day, UUID entry, String word, int times) {
        jdbc.update("INSERT INTO statistics.word_lookups (day, song_id, entry_id, word, times) VALUES (?, ?, ?::uuid, ?, ?)",
                day, song, entry == null ? null : entry.toString(), word, times);
    }

    private void replay(UUID song, LocalDate day, UUID line, int times) {
        jdbc.update("INSERT INTO statistics.line_replays (day, song_id, line_id, times) VALUES (?, ?, ?, ?)", day, song, line, times);
    }

    private UUID song(String title, String status) {
        UUID artist = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, ?, ?, 'de', 'A1', 8000, ?, 'own_recording', 'Silence.', ?, CASE WHEN ? = 'PUBLISHED' THEN now() END)
                """, id, "test-" + id, title, artist, status, "audio/" + id + ".mp3", status);
        return id;
    }

    private UUID line(UUID songId, int index, String text) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.song_line (id, song_id, line_index, raw_text, start_ms, end_ms) VALUES (?, ?, ?, ?, ?, ?)",
                id, songId, index, text, index * 2000, index * 2000 + 1500);
        return id;
    }

    private String word(UUID lineId, String text, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, match_status)
                VALUES (?, ?, 0, ?, ?, 'NOUN', '{}', 0, 4, ?)
                """, id, lineId, text, text, status);
        return id.toString();
    }
}
