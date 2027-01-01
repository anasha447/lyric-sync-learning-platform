package de.anashabib.lyricsync.catalog;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.dictionary.application.port.in.ImportDictionaryUseCase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** After a change nobody gets an old copy: not from our memory, and not from Cloudflare. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestLogin.AsAdmin.class})
class LibraryFreshnessTest {

    private static final Duration PATIENCE = Duration.ofSeconds(20);
    private static final FakeCloudflare cloudflare = new FakeCloudflare();

    @DynamicPropertySource
    static void purgeAtTheFake(DynamicPropertyRegistry registry) {
        registry.add("app.cdn.cloudflare.base-url", cloudflare::url);
        registry.add("app.cdn.cloudflare.zone-id", () -> "zone-1");
        registry.add("app.cdn.cloudflare.purge-token", () -> "secret");
    }

    @AfterAll
    static void stop() {
        cloudflare.stop();
    }

    @Autowired MockMvc mockMvc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;
    @Autowired CacheManager caches;
    @Autowired JdbcTemplate jdbc;
    @Autowired IncompleteEventPublications outbox;
    @Autowired ImportDictionaryUseCase dictionary;

    @BeforeEach
    void startClean() {
        awaitEmptyOutbox();
        cloudflare.reset();
    }

    @Test
    void publishingAndUnpublishingChangeTheLibraryAtOnce() throws Exception {
        Song song = readyForReview("Es klappert die Mühle", CefrLevel.A2);
        String page = "/api/songs/" + song.slug().value();
        mockMvc.perform(get(page)).andExpect(status().isNotFound());

        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/publish"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get(page)).andExpect(status().isOk());
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(cloudflare.purges()).hasSize(1));
        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/publish")).andExpect(status().isConflict());

        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/unpublish"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("READY_FOR_REVIEW"));
        mockMvc.perform(get(page)).andExpect(status().isNotFound());
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(cloudflare.purges()).hasSize(2));
    }

    @Test
    void aSongWithoutALevelStaysUnpublished() throws Exception {
        Song song = readyForReview("Ohne Stufe", null);

        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/publish"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Set a level before publishing"));

        mockMvc.perform(get("/api/songs/" + song.slug().value())).andExpect(status().isNotFound());
        assertThat(cloudflare.purges()).isEmpty();
    }

    @Test
    void whenCloudflareDoesNotAnswerThePurgeIsRepeated() throws Exception {
        cloudflare.answers(503, "{}");
        Song song = readyForReview("Horch was kommt von draußen rein", CefrLevel.A2);

        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/publish")).andExpect(status().isOk());
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(cloudflare.purges()).hasSize(1));
        assertThat(waiting()).isEqualTo(1);

        cloudflare.answers(200, "{\"success\": true}");
        await().atMost(PATIENCE).untilAsserted(() -> { // OutboxConfig does this every minute
            outbox.resubmitIncompletePublicationsOlderThan(Duration.ZERO);
            assertThat(waiting()).isZero();
        });
        assertThat(cloudflare.purges()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void anImportOfTheDictionaryClearsOurMemoryBeforeCloudflare() throws Exception {
        Song song = readyForReview("Im Frühtau zu Berge", CefrLevel.B1);
        mockMvc.perform(post("/api/admin/songs/" + song.id() + "/publish"));
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(cloudflare.purges()).hasSize(1));
        awaitEmptyOutbox();
        mockMvc.perform(get("/api/songs/" + song.slug().value()));
        mockMvc.perform(get("/api/songs"));
        assertThat(copiesInMemory()).isEqualTo(3); // the song, the page and the orders it can be sorted by
        List<Long> leftWhenCloudflareIsAsked = new CopyOnWriteArrayList<>();
        cloudflare.reset();
        cloudflare.onPurge(() -> leftWhenCloudflareIsAsked.add(copiesInMemory()));

        dictionary.importFrom(Path.of("src/test/resources/dictionary/wiktionary-sample.jsonl"));

        // the other way round, Cloudflare could fetch the old copy from us and keep it for a day
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(leftWhenCloudflareIsAsked).containsExactly(0L));
    }

    private long copiesInMemory() {
        return caches.getCacheNames().stream()
                .mapToLong(name -> ((CaffeineCache) caches.getCache(name)).getNativeCache().asMap().size()).sum();
    }

    private void awaitEmptyOutbox() {
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(waiting()).isZero());
    }

    private int waiting() {
        return jdbc.queryForObject("SELECT count(*) FROM events.event_publication", Integer.class);
    }

    private Song readyForReview(String title, CefrLevel level) {
        UUID artistId = artists.findByNameIgnoringCase("Traditional")
                .orElseGet(() -> artists.save(new Artist(null, "Traditional"))).id();
        return songs.save(TestSongs.readyForReview(artistId, title, level));
    }
}
