package de.anashabib.lyricsync.learning;

import com.jayway.jsonpath.JsonPath;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The learner from the account to the database, with a real Postgres and RabbitMQ. */
@SpringBootTest
@RecordApplicationEvents
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LearnerApiTest {

    private static final String LEARNER = "/api/me/learner";
    private static final String IMPORT = "/api/me/guest-import";
    private static final String PROGRESS = "/api/progress";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired RabbitTemplate rabbit;
    @Autowired LearnerUseCase learners;

    private final UUID anna = UUID.randomUUID();
    private UUID published;
    private UUID draft;

    @BeforeEach
    void songs() {
        UUID artist = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        published = song(artist, "PUBLISHED");
        draft = song(artist, "DRAFT");
    }

    @Test
    void aNewAccountGetsItsLearnerAndTheSameNewsTwiceChangesNothing() throws Exception {
        // exactly what the identity-service sends
        Map<String, Object> news = Map.of("accountId", anna, "emailVerified", false);
        rabbit.convertAndSend("lyricsync", "account.created", news);
        waitUntil(() -> count("learner WHERE account_id", anna) == 1);
        send(patch(LEARNER), "{\"displayName\": \"Anna\"}").andExpect(status().isOk());

        rabbit.convertAndSend("lyricsync", "account.created", news);
        UUID next = UUID.randomUUID();
        rabbit.convertAndSend("lyricsync", "account.created", Map.of("accountId", next, "emailVerified", true));
        waitUntil(() -> count("learner WHERE account_id", next) == 1); // so the second one before it was handled too

        send(get(LEARNER), null).andExpect(jsonPath("$.displayName").value("Anna"));
        assertThat(count("learner WHERE account_id", anna)).isEqualTo(1);
    }

    @Test
    void theBrowserCanBeFasterThanTheNews() throws Exception {
        send(get(LEARNER), null).andExpect(status().isOk()).andExpect(content().json("""
                {"displayName": null, "level": null, "learningReasons": [], "timezone": "UTC",
                 "settings": {"playbackSpeed": 1.0, "genderColours": true}, "hintsSeen": []}"""));

        learners.create(anna); // and then the news arrives
        assertThat(count("learner WHERE account_id", anna)).isEqualTo(1);
    }

    @Test
    void aChangeIsKeptAndTheRestStays() throws Exception {
        send(patch(LEARNER), """
                {"displayName": "Anna", "level": "A2", "learningReasons": ["WORK", "MOVING"],
                 "timezone": "Europe/Berlin", "settings": {"playbackSpeed": 0.75, "genderColours": false}, "hintsSeen": ["press-and-hold"]}""")
                .andExpect(status().isOk());
        send(patch(LEARNER), "{\"level\": \"B1\", \"settings\": {\"genderColours\": true}, \"hintsSeen\": [\"colours\"]}")
                .andExpect(status().isOk());

        send(get(LEARNER), null).andExpect(content().json("""
                {"displayName": "Anna", "level": "B1", "learningReasons": ["MOVING", "WORK"],
                 "timezone": "Europe/Berlin", "settings": {"playbackSpeed": 0.75, "genderColours": true},
                 "hintsSeen": ["colours", "press-and-hold"]}"""));
    }

    @Test
    void aWrongValueSaysWhichFieldAndChangesNothing() throws Exception {
        send(patch(LEARNER), "{\"displayName\": \"Anna\", \"timezone\": \"Berlin\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].field").value("timezone"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a timezone like Europe/Berlin"));
        send(patch(LEARNER), "{\"level\": \"C2\"}").andExpect(status().isBadRequest());
        send(patch(LEARNER), "not json").andExpect(status().isBadRequest());

        send(get(LEARNER), null).andExpect(jsonPath("$.displayName").isEmpty());
    }

    @Test
    void aCompletedSongCountsOnceAndKeepsItsFirstTime() throws Exception {
        send(post(complete(published)), null).andExpect(status().isNoContent());
        Instant first = completedAt();
        send(post(complete(published)), null).andExpect(status().isNoContent());

        assertThat(completedAt()).isEqualTo(first);
        assertThat(count("song_completion WHERE learner_id", anna)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT times FROM learning.song_completion WHERE learner_id = ?", Integer.class, anna)).isEqualTo(2);
    }

    @Test
    void theProgressCountsOnlyTheLibraryAsItIsNow() throws Exception {
        // other tests leave songs in the same database, so only the difference counts
        int before = level("A1", "published");
        UUID second = song(jdbc.queryForObject("SELECT artist_id FROM catalog.song WHERE id = ?", UUID.class, published), "PUBLISHED");
        send(post(complete(published)), null);
        send(post(complete(second)), null);

        assertThat(level("A1", "published")).isEqualTo(before + 1);
        assertThat(level("A1", "completed")).isEqualTo(2);
        send(get(PROGRESS), null).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.levels[*].level").value(contains("A1", "A2", "B1", "B2")))
                .andExpect(jsonPath("$.levels[1].completed").value(0))
                .andExpect(jsonPath("$.completedSongs").value(containsInAnyOrder(published.toString(), second.toString())));

        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", second);
        assertThat(level("A1", "published")).isEqualTo(before);
        assertThat(level("A1", "completed")).isEqualTo(1);
        send(get(PROGRESS), null).andExpect(jsonPath("$.completedSongs").value(contains(published.toString())));
    }

    @Test
    void theProgressIsOnlyForTheLearnerThemselves() throws Exception {
        send(post(complete(published)), null);

        mockMvc.perform(get(PROGRESS).with(as(UUID.randomUUID(), "MEMBER"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.completedSongs").isEmpty());
        mockMvc.perform(get(PROGRESS)).andExpect(status().isUnauthorized());
    }

    @Test
    void theNewsAboutACompletedSongComesOnce(ApplicationEvents events) throws Exception {
        send(post(complete(published)), null);
        send(post(complete(published)), null);
        send(post(IMPORT), "{\"completedSongs\": [\"" + published + "\"]}");

        assertThat(events.stream(SongCompleted.class)).containsExactly(new SongCompleted(anna, published));
    }

    @Test
    void onlySongsFromTheLibraryCanBeCompleted() throws Exception {
        send(post(complete(draft)), null).andExpect(status().isNotFound());
        send(post(complete(UUID.randomUUID())), null).andExpect(status().isNotFound());

        assertThat(count("song_completion WHERE learner_id", anna)).isZero();
    }

    @Test
    void theGuestDataIsTakenOverOnce() throws Exception {
        String guest = """
                {"displayName": "Anna", "level": "A2", "learningReasons": ["CULTURE"], "timezone": "Europe/Berlin",
                 "hintsSeen": ["press-and-hold"], "completedSongs": ["%s", "%s", "%s", "%s", null]}"""
                .formatted(published, published, draft, UUID.randomUUID());
        send(post(IMPORT), guest).andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Anna"))
                .andExpect(jsonPath("$.level").value("A2"));
        assertThat(count("song_completion WHERE learner_id", anna)).isEqualTo(1); // no draft, no unknown song, no double

        send(patch(LEARNER), "{\"displayName\": \"\"}").andExpect(status().isOk());
        send(post(IMPORT), guest).andExpect(status().isOk()).andExpect(jsonPath("$.displayName").isEmpty());
    }

    @Test
    void aGuestWithoutAnythingIsFineToo() throws Exception {
        send(post(IMPORT), "{}").andExpect(status().isOk());
        send(post(IMPORT), "{\"completedSongs\": []}").andExpect(status().isOk());
    }

    @Test
    void changesAtTheSameMomentDoNotLoseEachOther() throws Exception {
        List<Callable<Integer>> changes = IntStream.range(0, 12).<Callable<Integer>>mapToObj(i -> () ->
                send(patch(LEARNER), "{\"hintsSeen\": [\"hint-" + (char) ('a' + i) + "\"]}").andReturn().getResponse().getStatus()).toList();
        try (var threads = Executors.newFixedThreadPool(6)) {
            for (var answer : threads.invokeAll(changes)) {
                assertThat(answer.get()).isEqualTo(200);
            }
        }

        send(get(LEARNER), null).andExpect(jsonPath("$.hintsSeen.length()").value(12));
    }

    @Test
    void nobodySeesSomebodyElsesLearner() throws Exception {
        send(patch(LEARNER), "{\"displayName\": \"Anna\"}").andExpect(status().isOk());

        mockMvc.perform(get(LEARNER).with(as(UUID.randomUUID(), "MEMBER"))).andExpect(jsonPath("$.displayName").isEmpty());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request.with(as(anna, "MEMBER")));
    }

    private static String complete(UUID song) {
        return "/api/progress/songs/" + song + "/complete";
    }

    private int level(String level, String number) throws Exception {
        List<Integer> found = JsonPath.read(send(get(PROGRESS), null).andReturn().getResponse().getContentAsString(),
                "$.levels[?(@.level == '" + level + "')]." + number);
        return found.getFirst();
    }

    private int count(String tableAndColumn, UUID id) {
        return jdbc.queryForObject("SELECT count(*) FROM learning." + tableAndColumn + " = ?", Integer.class, id);
    }

    private Instant completedAt() {
        return jdbc.queryForObject("SELECT completed_at FROM learning.song_completion WHERE learner_id = ?", java.sql.Timestamp.class, anna).toInstant();
    }

    private static void waitUntil(Callable<Boolean> done) throws Exception {
        Instant end = Instant.now().plus(Duration.ofSeconds(15));
        while (!done.call()) {
            assertThat(Instant.now()).as("still waiting").isBefore(end);
            Thread.sleep(50);
        }
    }

    private UUID song(UUID artist, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, 'Test', ?, 'de', 'A1', 8000, ?, 'own_recording', 'Silence.', ?, CASE WHEN ? = 'PUBLISHED' THEN now() END)
                """, id, "test-" + id, artist, status, "audio/" + id + ".mp3", status);
        return id;
    }
}
