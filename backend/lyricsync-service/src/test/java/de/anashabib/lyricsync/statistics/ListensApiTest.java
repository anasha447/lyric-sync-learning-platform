package de.anashabib.lyricsync.statistics;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Totals per day from the messages of many browsers, with a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ListensApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    private final UUID entry = UUID.randomUUID();
    private UUID song;
    private UUID line;
    private UUID gehst;
    private UUID ging;
    private UUID unknown;

    /** gehst and ging are both "gehen"; Xaver has no meaning. */
    @BeforeEach
    void aSong() {
        song = song("PUBLISHED");
        line = line(song);
        gehst = token(line, 0, "gehst", "gehen", entry);
        ging = token(line, 1, "ging", "gehen", entry);
        unknown = token(line, 2, "Xaver", "xaver", null);
    }

    @Test
    void aGuestsListenIsAddedToTheDay() throws Exception {
        send("{\"songId\": \"%s\", \"listened\": true, \"finished\": true}".formatted(song)).andExpect(status().isNoContent());
        send("{\"songId\": \"%s\", \"listened\": true}".formatted(song)).andExpect(status().isNoContent());

        assertThat(rows("SELECT listens || ' ' || full_listens FROM statistics.song_listens WHERE song_id = ?")).containsExactly("2 1");
    }

    @Test
    void lookupsCountPerWordAlsoWithoutAMeaningOrAListen() throws Exception {
        send("""
                {"songId": "%s", "lookups": [{"tokenId": "%s", "times": 2}, {"tokenId": "%s", "times": 1}, {"tokenId": "%s", "times": 3}]}
                """.formatted(song, gehst, ging, unknown)).andExpect(status().isNoContent());
        send("{\"songId\": \"%s\", \"lookups\": [{\"tokenId\": \"%s\", \"times\": 1}]}".formatted(song, unknown));

        assertThat(rows("SELECT word || ' ' || times || ' ' || (entry_id IS NOT NULL) FROM statistics.word_lookups WHERE song_id = ? ORDER BY word"))
                .containsExactlyInAnyOrder("gehen 3 true", "Xaver 4 false");
        assertThat(rows("SELECT 'listen' FROM statistics.song_listens WHERE song_id = ?")).isEmpty();
    }

    @Test
    void wordsAndLinesOfOtherSongsAreLeftOut() throws Exception {
        UUID otherLine = line(song("PUBLISHED"));
        UUID otherWord = token(otherLine, 0, "Haus", "Haus", entry);

        send("""
                {"songId": "%s", "lookups": [{"tokenId": "%s", "times": 1}, {"tokenId": "%s", "times": 1}],
                 "replays": [{"lineId": "%s", "times": 1}, {"lineId": "%s", "times": 2}]}
                """.formatted(song, otherWord, UUID.randomUUID(), otherLine, line)).andExpect(status().isNoContent());

        assertThat(rows("SELECT word FROM statistics.word_lookups WHERE song_id = ?")).isEmpty();
        assertThat(rows("SELECT line_id || ' ' || times FROM statistics.line_replays WHERE song_id = ?")).containsExactly(line + " 2");
    }

    @Test
    void onlySongsInTheLibraryCount() throws Exception {
        for (UUID id : List.of(song("READY_FOR_REVIEW"), UUID.randomUUID())) {
            send("{\"songId\": \"%s\", \"listened\": true}".formatted(id)).andExpect(status().isNotFound());
            assertThat(jdbc.queryForList("SELECT 1 FROM statistics.song_listens WHERE song_id = ?", id)).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"listened\": true}",
            "{\"songId\": \"SONG\", \"finished\": true}",
            "{\"songId\": \"SONG\", \"lookups\": [{\"tokenId\": \"SONG\", \"times\": 21}]}",
            "{\"songId\": \"SONG\", \"replays\": [{\"lineId\": \"SONG\", \"times\": 0}]}",
            "{\"songId\": \"SONG\", \"replays\": [{\"times\": 1}]}",
            "{\"songId\": \"SONG\", \"lookups\": [null]}",
            "{\"songId\": \"SONG\", \"lookups\": MANY}",
    })
    void aMessageHasLimits(String json) throws Exception {
        String many = IntStream.range(0, 101).mapToObj(i -> "{\"tokenId\": \"" + UUID.randomUUID() + "\", \"times\": 1}")
                .collect(Collectors.joining(",", "[", "]"));
        send(json.replace("MANY", many).replace("SONG", song.toString())).andExpect(status().isBadRequest());
    }

    @Test
    void messagesAtTheSameMomentAllCount() throws Exception {
        List<Callable<Integer>> browsers = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            // half of them name the words the other way round: that must not end in a deadlock
            UUID first = i % 2 == 0 ? gehst : unknown;
            UUID second = i % 2 == 0 ? unknown : gehst;
            String json = """
                    {"songId": "%s", "listened": true, "finished": true, "replays": [{"lineId": "%s", "times": 1}],
                     "lookups": [{"tokenId": "%s", "times": 1}, {"tokenId": "%s", "times": 1}]}""".formatted(song, line, first, second);
            browsers.add(() -> send(json).andReturn().getResponse().getStatus());
        }
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            for (Future<Integer> answer : pool.invokeAll(browsers)) {
                assertThat(answer.get()).isEqualTo(204);
            }
        }

        assertThat(rows("SELECT listens || ' ' || full_listens FROM statistics.song_listens WHERE song_id = ?")).containsExactly("40 40");
        assertThat(rows("SELECT times::text FROM statistics.word_lookups WHERE song_id = ?")).containsExactly("40", "40");
        assertThat(rows("SELECT times::text FROM statistics.line_replays WHERE song_id = ?")).containsExactly("40");
    }

    @Test
    void theTablesHaveNoPlaceForAPerson() {
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT column_name::text FROM information_schema.columns WHERE table_schema = 'statistics'
                """, String.class)).containsExactlyInAnyOrder("day", "song_id", "listens", "full_listens", "entry_id", "word", "times", "line_id", "text");
    }

    private ResultActions send(String json) throws Exception {
        return mockMvc.perform(post("/api/listens").header("Origin", TestLogin.OUR_SITE).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private List<String> rows(String sql) {
        return jdbc.queryForList(sql, String.class, song);
    }

    private UUID song(String status) {
        UUID artist = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, 'Test', ?, 'de', 'A1', 8000, ?, 'own_recording', 'Silence.', ?, CASE WHEN ? = 'PUBLISHED' THEN now() END)
                """, id, "test-" + id, artist, status, "audio/" + id + ".mp3", status);
        return id;
    }

    private UUID line(UUID songId) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.song_line (id, song_id, line_index, raw_text, start_ms, end_ms) VALUES (?, ?, 0, 'Eine Zeile', 0, 1500)", id, songId);
        return id;
    }

    private UUID token(UUID lineId, int index, String text, String lemma, UUID entryId) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, dictionary_entry_id, match_status)
                VALUES (?, ?, ?, ?, ?, 'VERB', '{}', ?, ?, ?, ?)
                """, id, lineId, index, text, lemma, index * 3, index * 3 + 2, entryId, entryId == null ? "UNMATCHED" : "MATCHED");
        return id;
    }
}
