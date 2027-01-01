package de.anashabib.lyricsync.catalog;

import org.springframework.test.web.servlet.ResultActions;
import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Upload → RabbitMQ → tokens, with a real broker and database. The test plays the nlp-service. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class IngestionPipelineTest {

    private static final String TO_NLP = "nlp.song-ingested";
    private static final Duration PATIENCE = Duration.ofSeconds(20);

    @TempDir
    static Path audioRoot;

    @DynamicPropertySource
    static void storeAudioInATempDir(DynamicPropertyRegistry registry) {
        registry.add("app.storage.audio-root", audioRoot::toString);
    }

    /** Answers like DeepL: every line comes back in capitals. */
    static final FakeDeepL deepl = new FakeDeepL();

    @DynamicPropertySource
    static void translateWithTheFake(DynamicPropertyRegistry registry) {
        registry.add("app.translation.deepl.base-url", deepl::url);
        registry.add("app.translation.deepl.api-key", () -> "test-key:fx");
        registry.add("app.ai.cloudflare.base-url", deepl::url);
        registry.add("app.ai.cloudflare.account-id", () -> "acc");
        registry.add("app.ai.cloudflare.token", () -> "test-token");
    }

    @BeforeEach
    void deepLWorks() {
        deepl.reset();
    }

    @AfterAll
    static void stopDeepL() {
        deepl.stop();
    }

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired RabbitTemplate rabbit;
    @Autowired RabbitMQContainer broker;
    @Autowired PostgreSQLContainer postgres;
    @Autowired IncompleteEventPublications outbox;
    @Autowired RecordAnalysisUseCase results;

    @Test
    void anUploadedSongComesBackWithItsTokens() throws Exception {
        addToDictionary("anrufen", "VERB", null);
        addToDictionary("Haus", "NOUN", "NEUTER");
        UUID song = upload("Ich rufe an");

        JsonNode sent = receive(song);
        assertThat(sent.at("/lines")).hasSize(2); // the instrumental line isn't sent
        assertThat(sent.at("/lines/0/text").asString()).isEqualTo("Ich rufe dich an");
        assertThat(sent.at("/lines/1/index").asInt()).isEqualTo(2);
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(waitingInOutbox()).isZero());

        answer(analysed(sent));
        awaitStatus(song, "READY_FOR_REVIEW");

        assertThat(jdbc.queryForList("""
                SELECT t.surface || ' ' || t.lemma || ' ' || t.char_start || '-' || t.char_end
                       || coalesce(' ' || t.separable_lemma || ' with ' || p.surface, '')
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                LEFT JOIN catalog.token p ON p.id = t.partner_token_id
                WHERE l.song_id = ? ORDER BY l.line_index, t.token_index""", String.class, song))
                .containsExactly("Ich ich 0-3", "rufe rufen 4-8 anrufen with an", "an an 14-16 anrufen with rufe",
                        "Haus Haus 0-4");
        assertThat(jdbc.queryForObject("""
                SELECT morph ->> 'Gender' FROM catalog.token WHERE surface = 'Haus' AND line_id IN
                (SELECT id FROM catalog.song_line WHERE song_id = ?)""", String.class, song)).isEqualTo("Neut");

        assertThat(jdbc.queryForList("""
                SELECT t.surface || ' ' || t.match_status || coalesce(' ' || e.lemma, '')
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                LEFT JOIN dictionary.dictionary_entry e ON e.id = t.dictionary_entry_id
                WHERE l.song_id = ? ORDER BY l.line_index, t.token_index""", String.class, song))
                .containsExactly("Ich UNMATCHED", "rufe MATCHED anrufen", "an MATCHED anrufen", "Haus MATCHED Haus");

        jdbc.update("UPDATE catalog.song SET status = 'PUBLISHED', published_at = now(), cefr_level = 'A1' WHERE id = ?", song);
        jdbc.update("UPDATE dictionary.dictionary_entry SET present_tense = 'er ruft an' WHERE lemma = 'anrufen'");
        JsonNode lines = json.readTree(mockMvc.perform(get("/api/songs/ich-rufe-an")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).get("lines");
        JsonNode rufe = lines.at("/0/tokens/1");
        JsonNode an = lines.at("/0/tokens/2");
        assertThat(lines.at("/0/text").asString().substring(rufe.get("start").asInt(), rufe.get("end").asInt())).isEqualTo("rufe");
        assertThat(rufe.get("partnerTokenId")).isEqualTo(an.get("id"));
        assertThat(an.get("partnerTokenId")).isEqualTo(rufe.get("id"));
        assertThat(rufe.get("separableLemma").asString()).isEqualTo("anrufen");
        assertThat(rufe.at("/meanings/0").asString()).isEqualTo("a meaning");
        assertThat(rufe.at("/present").asString()).isEqualTo("er ruft an");
        assertThat(rufe.at("/perfect").isNull()).as("unknown").isTrue();
        assertThat(lines.at("/0/tokens/0/meanings")).as("Ich is unmatched").isEmpty();
        assertThat(lines.at("/1/tokens")).as("instrumental").isEmpty();
        assertThat(lines.at("/2/tokens/0/gender").asString()).isEqualTo("NEUTER");
        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", song);

        answer(analysed(sent)); // RabbitMQ may deliver a message twice
        answer(analysed(UUID.randomUUID().toString(), UUID.randomUUID().toString())); // and a song may be gone
        await().during(Duration.ofSeconds(2)).atMost(PATIENCE).untilAsserted(() -> {
            assertThat(tokens(song)).isEqualTo(4);
            assertThat(statusOf(song)).isEqualTo("READY_FOR_REVIEW");
        });
        mockMvc.perform(get("/api/admin/songs/" + song + "/cases")).andExpect(jsonPath("$.open").value(1))
                .andExpect(jsonPath("$.lines[0].groups[0].text").value("rufe"))
                .andExpect(jsonPath("$.lines[0].groups[0].decidedBy").value("anrufen"))
                .andExpect(jsonPath("$.lines[0].groups[0].secondOpinion").value("AKKUSATIV"));
    }

    @Test
    void aSongWithMarkedLyricsWaitsForTheAdmin() throws Exception {
        deepl.marksInLyrics("""
                [{"line": 1, "wrong": "rufe", "reason": "why", "suggestions": ["rufen"]}]""");
        UUID song = upload("Verhört");
        await().atMost(PATIENCE).untilAsserted(() -> lyricsCheck(song).andExpect(jsonPath("$.state").value("DONE")));
        String check = lyricsCheck(song).andExpect(jsonPath("$.open").value(1)).andReturn().getResponse().getContentAsString();
        assertThat(statusOf(song)).isEqualTo("DRAFT");
        assertThat(rabbit.receive(TO_NLP, 500)).as("not sent yet").isNull();
        assertThat(deepl.translateRequests()).isZero();

        mockMvc.perform(put("/api/admin/lyrics-marks/" + json.readTree(check).at("/marks/0/id").asString() + "/decision")
                .contentType("application/json").content("{\"decision\": \"ACCEPTED\", \"correction\": \"rief\"}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze")).andExpect(status().isAccepted());

        assertThat(receive(song).at("/lines/0/text").asString()).isEqualTo("Ich rief dich an");
    }

    @Test
    void withoutTheAiTheAdminRepeatsTheCheckOrGoesOn() throws Exception {
        deepl.lyricsCheckFails();
        UUID song = upload("Ohne KI");
        await().atMost(PATIENCE).untilAsserted(() -> lyricsCheck(song).andExpect(jsonPath("$.state").value("UNAVAILABLE")));
        assertThat(statusOf(song)).isEqualTo("DRAFT");

        deepl.reset();
        mockMvc.perform(post("/api/admin/songs/" + song + "/lyrics-check")).andExpect(status().isAccepted());

        receive(song); // nothing marked, so it went on by itself
        assertThat(statusOf(song)).isEqualTo("PROCESSING");
    }

    private ResultActions lyricsCheck(UUID song) throws Exception {
        return mockMvc.perform(get("/api/admin/songs/" + song + "/lyrics-check"));
    }

    @Test
    void everyLineIsTranslatedOnceEvenWhenStoringTheWordsFailsAtFirst() throws Exception {
        UUID song = upload("Übersetzt");
        JsonNode firstTry = receive(song);

        // the tokens can't be stored: the listener tries three times and gives up
        JdbcTemplate owner = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        owner.execute("ALTER TABLE catalog.token ADD CONSTRAINT no_words CHECK (false) NOT VALID");
        try {
            answer(analysed(firstTry));
            awaitStatus(song, "FAILED");
        } finally {
            owner.execute("ALTER TABLE catalog.token DROP CONSTRAINT no_words");
        }
        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze")).andExpect(status().isAccepted());
        answer(analysed(receive(song)));
        awaitStatus(song, "READY_FOR_REVIEW");

        assertThat(translationsOf(song)).containsExactly("ICH RUFE DICH AN", null, "HAUS");
        assertThat(deepl.translateRequests()).isEqualTo(1);
    }

    @Test
    void aSongIsReadyForReviewWithoutDeepLAndGetsItsTranslationsLater() throws Exception {
        deepl.quotaIsUsedUp();
        UUID song = upload("Ohne Übersetzung");
        JsonNode sent = receive(song);

        answer(analysed(sent));

        awaitStatus(song, "READY_FOR_REVIEW");
        assertThat(translationsOf(song)).containsOnlyNulls();
        assertThat(tokens(song)).isEqualTo(4);
        assertThat(deepl.translateRequests()).isZero();

        deepl.reset(); // a new month
        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze")).andExpect(status().isAccepted());
        answer(analysed(receive(song)));
        awaitStatus(song, "READY_FOR_REVIEW");
        assertThat(translationsOf(song)).containsExactly("ICH RUFE DICH AN", null, "HAUS");
        assertThat(tokens(song)).isEqualTo(4);
    }

    @Test
    void aFailedSongShowsWhyAndCanBeAnalysedAgain() throws Exception {
        UUID song = upload("Kaputtes Lied");
        Message sent = receiveMessage();
        // what the nlp-service does with a song it can't analyse
        rabbit.send("lyricsync.dead", "song.ingested", MessageBuilder.fromClonedMessage(sent)
                .setHeader("x-failure-reason", "Line 2 is too long").build());

        awaitStatus(song, "FAILED");
        mockMvc.perform(get("/api/admin/songs/" + song))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureReason").value("Line 2 is too long"));

        // leftovers from an earlier analysis must not survive the next one
        jdbc.update("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end,
                                           match_status)
                SELECT gen_random_uuid(), id, 7, 'alt', 'alt', 'ADJ', '{}', 0, 3, 'UNMATCHED' FROM catalog.song_line WHERE song_id = ?
                """, song);
        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PROCESSING"))
                .andExpect(jsonPath("$.failureReason").doesNotExist());
        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze")).andExpect(status().isConflict());

        answer(analysed(receive(song)));
        awaitStatus(song, "READY_FOR_REVIEW");
        assertThat(tokens(song)).isEqualTo(4);
    }

    @Test
    void aSongWithoutAnAnswerFailsAndOnlyItsNewAnalysisCounts() throws Exception {
        UUID song = upload("Keine Antwort");
        Message first = receiveMessage();

        results.giveUpOnAnalysesStartedBefore(Instant.now().minus(Duration.ofHours(1)));
        assertThat(statusOf(song)).as("it has only just started").isEqualTo("PROCESSING");
        results.giveUpOnAnalysesStartedBefore(Instant.now().plusSeconds(1));
        assertThat(statusOf(song)).isEqualTo("FAILED");
        assertThat(reasonOf(song)).isEqualTo("The word analysis gave no answer in time. Analyse the song again.");

        answer(analysed(first)); // late: the song has already failed
        await().during(Duration.ofSeconds(2)).atMost(PATIENCE).untilAsserted(() ->
                assertThat(statusOf(song)).isEqualTo("FAILED"));

        mockMvc.perform(post("/api/admin/songs/" + song + "/analyze")).andExpect(status().isAccepted());
        Message second = receiveMessage();
        rabbit.send("lyricsync.dead", "song.ingested", first); // later still: the first run is given up
        answer(analysed(first));
        await().during(Duration.ofSeconds(2)).atMost(PATIENCE).untilAsserted(() ->
                assertThat(statusOf(song)).as("the second run goes on").isEqualTo("PROCESSING"));
        assertThat(tokens(song)).isZero();

        answer(analysed(second));
        awaitStatus(song, "READY_FOR_REVIEW");
        assertThat(tokens(song)).isEqualTo(4);
    }

    @Test
    void aSongThatKillsTheNlpServiceIsNotTriedForever() throws Exception {
        UUID song = upload("Absturz");

        var factory = ((CachingConnectionFactory) rabbit.getConnectionFactory()).getRabbitConnectionFactory();
        await().atMost(PATIENCE).pollInterval(Duration.ofMillis(200)).until(() -> {
            try (var connection = factory.newConnection()) {
                connection.createChannel().basicGet(TO_NLP, false); // taken, never acknowledged: a crash
            }
            return "FAILED".equals(statusOf(song));
        });

        assertThat(reasonOf(song)).isEqualTo("The word analysis stopped unexpectedly, several times in a row");
    }

    @Test
    void anAnalysisOfAnotherTextFailsTheSong() throws Exception {
        UUID song = upload("Falscher Text");
        JsonNode sent = receive(song);

        answer(analysed(sent).replace("\"rufe\"", "\"rief\""));

        awaitStatus(song, "FAILED");
        assertThat(reasonOf(song)).isEqualTo("The word analysis doesn't fit the song: Line 0 doesn't have 'rief' at 4");
        assertThat(tokens(song)).isZero();
    }

    @Test
    void anUploadWhileRabbitMqIsDownIsSentLater() throws Exception {
        broker.execInContainer("rabbitmqctl", "stop_app");
        UUID song;
        try {
            song = upload("Funkstille"); // still 201: the message waits in the outbox
            assertThat(waitingInOutbox()).isPositive();
        } finally {
            broker.execInContainer("rabbitmqctl", "start_app");
            broker.execInContainer("rabbitmqctl", "await_startup");
        }

        await().atMost(Duration.ofSeconds(60)).ignoreExceptions().untilAsserted(() -> {
            outbox.resubmitIncompletePublicationsOlderThan(Duration.ZERO); // OutboxConfig does this every minute
            assertThat(waitingInOutbox()).isZero();
        });
        assertThat(receive(song).at("/lines")).hasSize(2);
    }

    /** The only words this test's dictionary has. */
    private void addToDictionary(String lemma, String partOfSpeech, String gender) {
        jdbc.update("DELETE FROM dictionary.dictionary_entry WHERE lemma IN (?, 'ich')", lemma);
        jdbc.update("""
                WITH entry AS (
                    INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                    VALUES (?, ?, ?, ARRAY['a meaning'], 'manual') RETURNING id, lemma)
                INSERT INTO dictionary.dictionary_form (form, entry_id, tags) SELECT lemma, id, '{}' FROM entry
                """, lemma, partOfSpeech, gender);
    }

    private UUID upload(String title) throws Exception {
        String body = mockMvc.perform(multipart("/api/admin/songs")
                        .file(new MockMultipartFile("audio", "song.mp3", "audio/mpeg",
                                ("ID3" + title).getBytes(StandardCharsets.UTF_8)))
                        .param("lrcText", "[00:01.00]Ich rufe dich an\n[00:05.00]\n[00:09.00]Haus")
                        .param("title", title)
                        .param("artistName", "Traditional")
                        .param("licenseType", "public_domain")
                        .param("licenseNote", "Public domain, Wikisource")
                        .param("durationMs", "60000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT")) // until the AI has read the lyrics
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(body).get("id").asString());
    }

    private JsonNode receive(UUID song) {
        JsonNode message = json.readTree(receiveMessage().getBody());
        assertThat(message.get("songId").asString()).isEqualTo(song.toString());
        return message;
    }

    private Message receiveMessage() {
        Message message = rabbit.receive(TO_NLP, PATIENCE.toMillis());
        assertThat(message).as("a message for the nlp-service").isNotNull();
        return message;
    }

    /** As the nlp-service sends it: plain JSON, no Java type headers. */
    private void answer(String body) {
        rabbit.send("lyricsync", "song.analyzed", MessageBuilder
                .withBody(body.getBytes(StandardCharsets.UTF_8)).setContentType("application/json").build());
    }

    private String analysed(Message request) {
        return analysed(json.readTree(request.getBody()));
    }

    /** The answer names the song and the run of the request, like the nlp-service's. */
    private static String analysed(JsonNode request) {
        return analysed(request.get("songId").asString(), request.get("runId").asString());
    }

    private static String analysed(String song, String run) {
        return """
                {"songId": "%s", "runId": "%s", "model": "de_core_news_md", "modelVersion": "3.8.0", "lines": [
                  {"index": 0, "tokens": [
                    {"index": 0, "text": "Ich", "start": 0, "end": 3, "lemma": "ich", "pos": "PRON", "morph": {},
                     "partnerIndex": null, "separableLemma": null},
                    {"index": 1, "text": "rufe", "start": 4, "end": 8, "lemma": "rufen", "pos": "VERB",
                     "morph": {"Tense": "Pres"}, "partnerIndex": 2, "separableLemma": "anrufen"},
                    {"index": 2, "text": "an", "start": 14, "end": 16, "lemma": "an", "pos": "ADP", "morph": {},
                     "partnerIndex": 1, "separableLemma": "anrufen"}],
                   "cases": [{"case": "AKKUSATIV", "rule": "OBJECT", "firstToken": 1, "lastToken": 1, "decidedBy": 1}]},
                  {"index": 2, "tokens": [
                    {"index": 0, "text": "Haus", "start": 0, "end": 4, "lemma": "Haus", "pos": "NOUN",
                     "morph": {"Gender": "Neut"}, "partnerIndex": null, "separableLemma": null}]}]}
                """.formatted(song, run);
    }

    private void awaitStatus(UUID song, String expected) {
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(statusOf(song)).isEqualTo(expected));
    }

    private String statusOf(UUID song) {
        return jdbc.queryForObject("SELECT status FROM catalog.song WHERE id = ?", String.class, song);
    }

    private String reasonOf(UUID song) {
        return jdbc.queryForObject("SELECT failure_reason FROM catalog.song WHERE id = ?", String.class, song);
    }

    private int tokens(UUID song) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM catalog.token t JOIN catalog.song_line l ON l.id = t.line_id WHERE l.song_id = ?
                """, Integer.class, song);
    }

    private List<String> translationsOf(UUID song) {
        return jdbc.queryForList("SELECT contextual_translation FROM catalog.song_line WHERE song_id = ? ORDER BY line_index",
                String.class, song);
    }

    private int waitingInOutbox() {
        return jdbc.queryForObject("SELECT count(*) FROM events.event_publication", Integer.class);
    }
}
