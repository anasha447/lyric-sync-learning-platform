package de.anashabib.lyricsync.learning;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.learning.application.port.in.DeleteLearnerUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Taking one's data along, and what is left after an account was deleted. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OwnDataApiTest {

    private static final String EXPORT = "/api/me/export";
    private static final String LEARNER = "/api/me/learner";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired RabbitTemplate rabbit;
    @Autowired DeleteLearnerUseCase deletion;

    private final UUID anna = UUID.randomUUID();
    private UUID song;
    private UUID word;

    @BeforeEach
    void aSongWithAWord() {
        UUID artist = UUID.randomUUID();
        song = UUID.randomUUID();
        UUID line = UUID.randomUUID();
        word = UUID.randomUUID();
        UUID entry = jdbc.queryForObject("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                VALUES ('Baum', 'NOUN', 'MASCULINE', ARRAY['tree'], 'manual')
                ON CONFLICT ON CONSTRAINT dictionary_entry_identity DO UPDATE SET meanings = excluded.meanings
                RETURNING id
                """, UUID.class);
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, 'Der Lindenbaum', ?, 'de', 'A1', 8000, 'PUBLISHED', 'own_recording', 'Silence.', ?, now())
                """, song, "test-" + song, artist, "audio/" + song + ".mp3");
        jdbc.update("INSERT INTO catalog.song_line (id, song_id, line_index, raw_text, start_ms, end_ms) VALUES (?, ?, 0, 'Der Baum', 0, 1500)", line, song);
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end, dictionary_entry_id, match_status)
                VALUES (?, ?, 1, 'Baum', 'Baum', 'NOUN', '{}', 4, 8, ?, 'MATCHED')
                """, word, line, entry);
    }

    @AfterEach
    void identityAnswersAgain() {
        TestLogin.accountIs(200, "{}");
    }

    @Test
    void theFileHoldsEverything() throws Exception {
        TestLogin.accountIs(200, "{\"email\": \"anna@example.com\", \"logins\": [{\"keepSignedIn\": true}]}");
        learnSomething();

        send(get(EXPORT), null).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"lyricsync-my-data.json\""))
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.account.email").value("anna@example.com"))
                .andExpect(jsonPath("$.account.logins[0].keepSignedIn").value(true))
                .andExpect(jsonPath("$.learner.displayName").value("Anna"))
                .andExpect(jsonPath("$.finishedSongs[0].title").value("Der Lindenbaum"))
                .andExpect(jsonPath("$.finishedSongs[0].times").value(1))
                .andExpect(jsonPath("$.daysWithASong.length()").value(1))
                .andExpect(jsonPath("$.savedWords[0].word").value("Baum"))
                .andExpect(jsonPath("$.savedWords[0].heardIn[0].title").value("Der Lindenbaum"))
                .andExpect(jsonPath("$.reviews[0].word").value("Baum"))
                .andExpect(jsonPath("$.favourites[0].title").value("Der Lindenbaum"))
                .andExpect(jsonPath("$.startedSongs[0].positionMs").value(3000))
                .andExpect(jsonPath("$.playedSongs[0].title").value("Der Lindenbaum"))
                .andExpect(jsonPath("$.reviews[0].exercises[0].knownInARow").value(1))
                .andExpect(jsonPath("$.reviews[0].exercises[1].knownInARow").value(0))
                .andExpect(jsonPath("$.reviews[0].answers[0].known").value(true));
    }

    @Test
    void everyTableAboutALearnerIsInTheFile() {
        // a new table has to be added to the export (StoredActivityReaderAdapter), and then here
        assertThat(jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname = 'learning'", String.class))
                .containsExactlyInAnyOrder("learner", "song_completion", "song_day", "saved_word", "sighting", "review_card", "review_progress", "review_log", "favourite", "started_song", "played_song",
                        "deleted_account"); // about nobody who is still here
    }

    @Test
    void halfAFileIsNeverGivenOut() throws Exception {
        TestLogin.accountIs(500, "");

        send(get(EXPORT), null).andExpect(status().isServiceUnavailable()).andExpect(header().string("Retry-After", "60"));
        mockMvc.perform(get(EXPORT)).andExpect(status().isUnauthorized());
    }

    @Test
    void aDeletedAccountLosesEverythingAndNothingBringsItBack() throws Exception {
        UUID ben = UUID.randomUUID();
        mockMvc.perform(patch(LEARNER).with(as(ben, "MEMBER")).contentType(MediaType.APPLICATION_JSON).content("{\"displayName\": \"Ben\"}"));
        learnSomething();

        rabbit.convertAndSend("lyricsync", "account.deleted", Map.of("accountId", anna)); // exactly what the identity-service sends
        waitUntil(() -> rows("learner WHERE account_id = ?", anna) == 0);

        for (String table : new String[]{"song_completion", "song_day", "saved_word", "review_card", "favourite", "started_song", "played_song"}) {
            assertThat(rows(table + " WHERE learner_id = ?", anna)).as(table).isZero();
        }
        // the token is still valid for some minutes
        send(get(LEARNER), null).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("This account was deleted."));
        send(patch(LEARNER), "{\"displayName\": \"Anna\"}").andExpect(status().isUnauthorized());
        send(post("/api/vocab"), "{\"tokenId\": \"" + word + "\"}").andExpect(status().isUnauthorized());
        send(post("/api/progress/songs/" + song + "/complete"), null).andExpect(status().isUnauthorized());
        assertThat(rows("learner WHERE account_id = ?", anna)).isZero();
        mockMvc.perform(get(LEARNER).with(as(ben, "MEMBER"))).andExpect(jsonPath("$.displayName").value("Ben"));
    }

    @Test
    void theNewsCanComeTwiceAndInTheWrongOrder() throws Exception {
        rabbit.convertAndSend("lyricsync", "account.deleted", Map.of("accountId", anna));
        rabbit.convertAndSend("lyricsync", "account.deleted", Map.of("accountId", anna));
        waitUntil(() -> rows("deleted_account WHERE account_id = ?", anna) == 1);

        UUID next = UUID.randomUUID();
        rabbit.convertAndSend("lyricsync", "account.created", Map.of("accountId", anna, "emailVerified", true));
        rabbit.convertAndSend("lyricsync", "account.created", Map.of("accountId", next, "emailVerified", true));
        waitUntil(() -> rows("learner WHERE account_id = ?", next) == 1); // so the one before it was handled too

        assertThat(rows("learner WHERE account_id = ?", anna)).isZero();
    }

    @Test
    void afterAMonthEvenTheIdIsForgotten() {
        UUID longAgo = UUID.randomUUID();
        deletion.delete(anna);
        deletion.delete(longAgo);
        jdbc.update("UPDATE learning.deleted_account SET deleted_at = now() - interval '31 days' WHERE account_id = ?", longAgo);

        deletion.forgetOldDeletions();

        assertThat(rows("deleted_account WHERE account_id = ?", longAgo)).isZero();
        assertThat(rows("deleted_account WHERE account_id = ?", anna)).isEqualTo(1);
    }

    private void learnSomething() throws Exception {
        send(patch(LEARNER), "{\"displayName\": \"Anna\"}").andExpect(status().isOk());
        send(post("/api/vocab"), "{\"tokenId\": \"" + word + "\"}").andExpect(status().isCreated());
        send(post("/api/progress/songs/" + song + "/complete"), null).andExpect(status().isNoContent());
        UUID card = jdbc.queryForObject("SELECT id FROM learning.review_card WHERE learner_id = ?", UUID.class, anna);
        send(post("/api/reviews/" + card + "/answer"), "{\"recall\": \"KNOWN\"}").andExpect(status().isOk());
        send(put("/api/favourites/" + song), null).andExpect(status().isNoContent());
        // completed songs leave the list, so this one is put there by hand
        jdbc.update("INSERT INTO learning.started_song (learner_id, song_id, position_ms, played_at) VALUES (?, ?, 3000, now())", anna, song);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request.with(as(anna, "MEMBER")));
    }

    private int rows(String tableAndCondition, UUID id) {
        return jdbc.queryForObject("SELECT count(*) FROM learning." + tableAndCondition, Integer.class, id);
    }

    private static void waitUntil(Callable<Boolean> done) throws Exception {
        Instant end = Instant.now().plus(Duration.ofSeconds(15));
        while (!done.call()) {
            assertThat(Instant.now()).as("still waiting").isBefore(end);
            Thread.sleep(50);
        }
    }
}
