package de.anashabib.lyricsync.learning;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What the admin sees of the learners. {@link TestLogin} plays the identity-service. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LearnerListApiTest {

    private static final String LEARNERS = "/api/admin/learners";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void noQuestionsYet() {
        TestLogin.questions().clear();
    }

    @AfterEach
    void identityAnswersAgain() {
        TestLogin.accountIs(200, "{}");
    }

    @Test
    void addsNamesAndLevelsToTheAccounts() throws Exception {
        UUID anna = learner("Anna", "A2");
        UUID justNow = UUID.randomUUID(); // has an account, but no learner yet
        TestLogin.accountIs(200, page(List.of(anna, justNow), 42));

        ask("?email=a%2Bb%26c&page=2").andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.totalItems").value(42))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items[0].displayName").value("Anna"))
                .andExpect(jsonPath("$.items[0].level").value("A2"))
                .andExpect(jsonPath("$.items[0].email").value(anna + "@example.com"))
                .andExpect(jsonPath("$.items[1].displayName").isEmpty());

        assertThat(TestLogin.questions()).containsExactly("/api/auth/accounts?email=a%2Bb%26c&page=2");
    }

    @Test
    void aFullPageCostsAsMuchAsOneLearner() throws Exception {
        TestLogin.accountIs(200, page(List.of(learner("Anna", "A1")), 1));
        List<String> forOne = queriesOf("");
        assertThat(TestLogin.questions()).hasSize(1);

        TestLogin.questions().clear();
        TestLogin.accountIs(200, page(IntStream.range(0, 20).mapToObj(n -> learner("Learner " + n, "B1")).toList(), 20));

        assertThat(queriesOf("")).isEqualTo(forOne).hasSize(1);
        assertThat(TestLogin.questions()).hasSize(1);
    }

    @Test
    void oneLearnerWithManySongsCostsAsMuchAsWithOne() throws Exception {
        UUID anna = learner("Anna", "A1");
        TestLogin.accountIs(200, account(anna));
        finished(anna, song("Lied"), 1);
        List<String> forOne = queriesOf("/" + anna);

        IntStream.range(0, 10).forEach(n -> finished(anna, song("Lied " + n), 1));

        assertThat(queriesOf("/" + anna)).isEqualTo(forOne).isNotEmpty();
    }

    @Test
    void showsOneLearnerWithTheirSongs() throws Exception {
        UUID anna = learner("Anna", "A2");
        jdbc.update("UPDATE learning.learner SET learning_reasons = ARRAY['WORK', 'CULTURE'] WHERE account_id = ?", anna);
        UUID often = song("Sowieso");
        finished(anna, song("Der Lindenbaum"), 1);
        finished(anna, often, 7);
        jdbc.update("INSERT INTO learning.favourite (learner_id, song_id, added_at) VALUES (?, ?, now())", anna, often);
        jdbc.update("INSERT INTO learning.song_day (learner_id, day) VALUES (?, DATE '2026-12-30'), (?, DATE '2026-12-28')", anna, anna);
        TestLogin.accountIs(200, account(anna));

        ask("/" + anna).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(anna + "@example.com"))
                .andExpect(jsonPath("$.signsInWith[0]").value("GOOGLE"))
                .andExpect(jsonPath("$.displayName").value("Anna"))
                .andExpect(jsonPath("$.learningReasons.length()").value(2))
                .andExpect(jsonPath("$.lastActiveOn").value("2026-12-30"))
                .andExpect(jsonPath("$.savedWords").value(0))
                .andExpect(jsonPath("$.favourites").value(1))
                .andExpect(jsonPath("$.finishedSongs[0].title").value("Sowieso"))
                .andExpect(jsonPath("$.finishedSongs[0].times").value(7))
                .andExpect(jsonPath("$.finishedSongs[1].title").value("Der Lindenbaum"));
    }

    @Test
    void countsLevelsAndReasons() throws Exception {
        TestLogin.accountIs(200, "{\"total\": 42, \"newThisMonth\": 9}");
        int before = jdbc.queryForObject("SELECT count(*) FROM learning.learner WHERE cefr_level = 'B2'", Integer.class);
        learner("Anna", "B2");

        ask("/totals").andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(42))
                .andExpect(jsonPath("$.newThisMonth").value(9))
                .andExpect(jsonPath("$.perLevel.B2").value(before + 1))
                .andExpect(jsonPath("$.perReason.length()").value(4));
    }

    @Test
    void saysWhatWentWrong() throws Exception {
        UUID somebody = UUID.randomUUID();
        TestLogin.accountIs(404, "{}");
        ask("/" + somebody).andExpect(status().isNotFound());
        TestLogin.accountIs(403, "{}"); // was an admin until a moment ago
        ask("").andExpect(status().isForbidden());
        TestLogin.accountIs(500, "");
        ask("").andExpect(status().isServiceUnavailable()).andExpect(header().string("Retry-After", "60"));
        ask("?page=-1").andExpect(status().isBadRequest());

        mockMvc.perform(get(LEARNERS).with(as(somebody, "MEMBER"))).andExpect(status().isForbidden());
        mockMvc.perform(get(LEARNERS)).andExpect(status().isUnauthorized());
    }

    /** The SQL of one request, as Spring and Hibernate log it. */
    private List<String> queriesOf(String address) throws Exception {
        List<Logger> loggers = Stream.of("org.springframework.jdbc.core.JdbcTemplate", "org.hibernate.SQL")
                .map(name -> (Logger) LoggerFactory.getLogger(name)).toList();
        ListAppender<ILoggingEvent> log = new ListAppender<>();
        log.start();
        List<Level> levels = loggers.stream().map(Logger::getLevel).toList();
        loggers.forEach(logger -> {
            logger.setLevel(Level.DEBUG);
            logger.addAppender(log);
        });
        try {
            ask(address).andExpect(status().isOk());
        } finally {
            IntStream.range(0, loggers.size()).forEach(n -> {
                loggers.get(n).detachAppender(log);
                loggers.get(n).setLevel(levels.get(n));
            });
        }
        String here = Thread.currentThread().getName(); // not what a job does at the same time
        return log.list.stream().filter(event -> event.getThreadName().equals(here)).map(ILoggingEvent::getFormattedMessage)
                .filter(message -> !message.equals("Executing prepared SQL query")).toList();
    }

    private ResultActions ask(String address) throws Exception {
        return mockMvc.perform(get(URI.create(LEARNERS + address)).with(as(UUID.randomUUID(), "ADMIN")));
    }

    private static String page(List<UUID> ids, int total) {
        return "{\"items\": [" + String.join(",", ids.stream().map(LearnerListApiTest::account).toList())
                + "], \"page\": 2, \"size\": 20, \"totalItems\": " + total + "}";
    }

    private static String account(UUID id) {
        return """
                {"id": "%s", "email": "%s@example.com", "emailConfirmed": true, "role": "MEMBER", "signsInWith": ["GOOGLE"],
                 "createdAt": "2026-12-03T10:00:00Z"}""".formatted(id, id);
    }

    private UUID learner(String name, String level) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO learning.learner (account_id, display_name, cefr_level, learning_reasons, timezone, playback_speed, gender_colours, hints_seen, created_at)
                VALUES (?, ?, ?, '{}', 'UTC', 1, true, '{}', now())
                """, id, name, level);
        return id;
    }

    private UUID song(String title) {
        UUID artist = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO catalog.artist (id, name) VALUES (?, ?)", artist, "Testchor " + artist);
        jdbc.update("""
                INSERT INTO catalog.song (id, slug, title, artist_id, language_code, cefr_level, duration_ms, status, license_type, license_note, audio_key, published_at)
                VALUES (?, ?, ?, ?, 'de', 'A1', 8000, 'PUBLISHED', 'own_recording', 'Silence.', ?, now())
                """, id, "test-" + id, title, artist, "audio/" + id + ".mp3");
        return id;
    }

    private void finished(UUID learner, UUID song, int times) {
        jdbc.update("INSERT INTO learning.song_completion (learner_id, song_id, completed_at, times) VALUES (?, ?, now(), ?)", learner, song, times);
    }
}
