package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedToken;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SongController.class)
@AutoConfigureMockMvc(addFilters = false) // who may ask is tested in WebSecurityTest
@TestPropertySource(properties = "app.storage.public-base-url=https://media.example.org/")
class SongControllerTest {

    private static final LibraryFilter NEWEST = new LibraryFilter(null, null, SongOrder.LATEST);

    @Autowired MockMvc mockMvc;
    @MockitoBean BrowseSongsUseCase browse;

    private final Song song = TestSongs.saved(TestSongs.published(UUID.randomUUID(), "Hänschen klein", CefrLevel.A1));

    @Test
    void returnsAPublishedSongWithItsAudioUrlAndCacheHeaders() throws Exception {
        when(browse.findPublished(new Slug("haenschen-klein"))).thenReturn(Optional.of(new PublishedSong(song, "Traditional")));

        mockMvc.perform(get("/api/songs/haenschen-klein"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", startsWith("\"v0-")))
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(header().string("Cache-Control", containsString("public")))
                .andExpect(header().string("Cache-Control", containsString("stale-while-revalidate=600")))
                // Cloudflare keeps it longer than a browser, because we can delete it there
                .andExpect(header().string("Cloudflare-CDN-Cache-Control", "max-age=86400, public, stale-if-error=604800"))
                .andExpect(header().string("Cache-Tag", "library"))
                .andExpect(jsonPath("$.title").value("Hänschen klein"))
                .andExpect(jsonPath("$.artist").value("Traditional"))
                .andExpect(jsonPath("$.level").value("A1"))
                .andExpect(jsonPath("$.audioUrl").value("https://media.example.org/audio/haenschen-klein.mp3"))
                .andExpect(jsonPath("$.lines[1].text").value("Zweite Zeile"))
                .andExpect(jsonPath("$.lines[1].startMs").value(5_000));
    }

    static Stream<RuntimeException> whatABusyDatabaseLooksLike() {
        return Stream.of(
                new CannotCreateTransactionException("no free connection"),
                new DataAccessResourceFailureException("no free connection"),
                new QueryTimeoutException("statement timeout"));
    }

    @ParameterizedTest
    @MethodSource("whatABusyDatabaseLooksLike")
    void aBusyDatabaseIsNoBugAndTheVisitorMayTryAgain(RuntimeException busy) throws Exception {
        when(browse.findPublished(any())).thenThrow(busy);

        mockMvc.perform(get("/api/songs/haenschen-klein"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "5"))
                .andExpect(jsonPath("$.title").value("Too busy"));
    }

    @Test
    void answers304WhenTheBrowserAlreadyHasThisVersion() throws Exception {
        when(browse.findPublished(any())).thenReturn(Optional.of(new PublishedSong(song, "Traditional")));

        mockMvc.perform(get("/api/songs/haenschen-klein").header("If-None-Match", etag()))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""));
    }

    @Test
    void newMeaningsReachABrowserThatHasTheSongAlready() throws Exception {
        when(browse.findPublished(any())).thenReturn(Optional.of(withWords("lake")));
        String before = etag();
        assertThat(etag()).isEqualTo(before);

        // a dictionary import changes meanings without touching the song
        when(browse.findPublished(any())).thenReturn(Optional.of(withWords("lake (still water)")));

        assertThat(etag()).isNotEqualTo(before);
    }

    /** The contract with the web app (PROJECT_SPEC 7.5): a field that changes here breaks the word card. */
    @Test
    void theJsonHasExactlyTheAgreedShape() throws Exception {
        when(browse.findPublished(any())).thenReturn(Optional.of(withWords("lake")));

        mockMvc.perform(get("/api/songs/haenschen-klein")).andExpect(content().json("""
                {
                  "id": "%s", "slug": "haenschen-klein", "title": "Hänschen klein", "artist": "Traditional", "level": "A1",
                  "durationMs": 60000, "audioUrl": "https://media.example.org/audio/haenschen-klein.mp3", "coverUrl": null,
                  "categories": [{"slug": "before-sleep", "name": "Before sleep"}],
                  "lines": [
                    {"index": 0, "text": "Erste Zeile", "startMs": 1000, "endMs": 5000, "instrumental": false,
                     "translation": null, "tokens": [
                      {"id": "00000000-0000-0000-0000-000000000001", "index": 0, "text": "See", "start": 0, "end": 3,
                       "lemma": "See", "pos": "NOUN", "gender": "MASCULINE",
                       "separableLemma": null, "partnerTokenId": null, "meanings": ["lake"],
                       "plural": "die Seen", "present": null, "past": null, "perfect": null},
                      {"id": "00000000-0000-0000-0000-000000000002", "index": 1, "text": "rufe", "start": 4, "end": 8,
                       "lemma": "rufen", "pos": "VERB", "gender": null,
                       "separableLemma": "anrufen", "partnerTokenId": "00000000-0000-0000-0000-000000000003",
                       "meanings": ["to call"],
                       "plural": null, "present": "er ruft an", "past": "er rief an", "perfect": "er hat angerufen"}],
                     "cases": [{"start": 0, "end": 3, "wordCase": "AKKUSATIV", "explanation": "why"}]},
                    {"index": 1, "text": "Zweite Zeile", "startMs": 5000, "endMs": 9000, "instrumental": false,
                     "translation": null, "tokens": [], "cases": []}
                  ]
                }""".formatted(song.id()), JsonCompareMode.STRICT));
    }

    private PublishedSong withWords(String meaningOfSee) {
        Token see = new Token(0, "See", 0, 3, "See", "NOUN", Map.of("Gender", "Masc"), null, null, new UUID(0, 9));
        Token rufe = new Token(1, "rufe", 4, 8, "rufen", "VERB", Map.of(), 2, "anrufen", new UUID(0, 8));
        return new PublishedSong(song, "Traditional", Map.of(0, List.of(
                new PublishedToken(new UUID(0, 1), null, see, "NOUN", List.of(meaningOfSee),
                        new KeyForms("die Seen", null, null, null)),
                new PublishedToken(new UUID(0, 2), new UUID(0, 3), rufe, "VERB", List.of("to call"),
                        new KeyForms(null, "er ruft an", "er rief an", "er hat angerufen")))),
                Map.of(0, List.of(new PublishedCase(0, 3, GrammarCase.AKKUSATIV, "why"))),
                List.of(new Category(new UUID(0, 7), new Slug("before-sleep"), "Before sleep")));
    }

    private String etag() throws Exception {
        return mockMvc.perform(get("/api/songs/haenschen-klein")).andReturn().getResponse().getHeader("ETag");
    }

    @Test
    void unknownOrUnpublishedSongIs404() throws Exception {
        when(browse.findPublished(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/songs/gibt-es-nicht"))
                .andExpect(status().isNotFound())
                // Cloudflare would keep a 404 for minutes, also after the song is published
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Type", "application/problem+json"));
    }

    @Test
    void aSlugThatCannotExistIs404NotA500() throws Exception {
        mockMvc.perform(get("/api/songs/Das Model!"))
                .andExpect(status().isNotFound());

        verifyNoInteractions(browse);
    }

    @Test
    void listsPublishedSongsForALevel() throws Exception {
        when(browse.listPublished(new LibraryFilter(CefrLevel.B1, null, SongOrder.LATEST), 1)).thenReturn(new SongPage<>(
                List.of(new SongSummary(UUID.fromString("00000000-0000-0000-0000-000000000001"), "die-gedanken-sind-frei", "Die Gedanken sind frei", "Traditional", CefrLevel.B1, 60_000, null,
                        List.of(new Category(new UUID(0, 9), new Slug("before-sleep"), "Before sleep")))),
                1, 20, 21));

        mockMvc.perform(get("/api/songs").param("level", "b1").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.items[0].slug").value("die-gedanken-sind-frei"))
                .andExpect(jsonPath("$.items[0].artist").value("Traditional"))
                .andExpect(jsonPath("$.items[0].categories[0].name").value("Before sleep"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalItems").value(21))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void aBrowserThatHasTheListGetsA304UntilTheListChanges() throws Exception {
        SongSummary first = new SongSummary(UUID.fromString("00000000-0000-0000-0000-000000000001"), "die-gedanken-sind-frei", "Die Gedanken sind frei", "Traditional", CefrLevel.B1, 60_000, null, List.of());
        SongSummary second = new SongSummary(UUID.fromString("00000000-0000-0000-0000-000000000002"), "die-loreley", "Die Loreley", "Traditional", CefrLevel.B1, 60_000, null, List.of());
        when(browse.listPublished(NEWEST, 0)).thenReturn(new SongPage<>(List.of(first), 0, 20, 1));
        String tag = mockMvc.perform(get("/api/songs"))
                .andExpect(header().string("Cloudflare-CDN-Cache-Control", containsString("max-age=86400")))
                .andExpect(header().string("Cache-Tag", "library"))
                .andReturn().getResponse().getHeader("ETag");

        mockMvc.perform(get("/api/songs").header("If-None-Match", tag)).andExpect(status().isNotModified());

        when(browse.listPublished(NEWEST, 0)).thenReturn(new SongPage<>(List.of(first, second), 0, 20, 2));
        mockMvc.perform(get("/api/songs").header("If-None-Match", tag)).andExpect(status().isOk());
    }

    @Test
    void sortsAndFiltersAndSaysWhichOrdersMakeSense() throws Exception {
        LibraryFilter asked = new LibraryFilter(CefrLevel.A2, new Slug("before-sleep"), SongOrder.SHORTEST);
        when(browse.listPublished(asked, 0)).thenReturn(new SongPage<>(List.of(), 0, 20, 0));
        when(browse.orders()).thenReturn(List.of(SongOrder.LATEST, SongOrder.SHORTEST));

        mockMvc.perform(get("/api/songs").param("level", "A2").param("category", "before-sleep").param("sort", "shortest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", contains("latest", "shortest")));

        verify(browse).listPublished(asked, 0);
        mockMvc.perform(get("/api/songs").param("sort", "title")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/songs").param("category", "Not a slug")).andExpect(status().isBadRequest());
    }

    @Test
    void listsEveryLevelWhenNoneIsGiven() throws Exception {
        when(browse.listPublished(NEWEST, 0)).thenReturn(new SongPage<>(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/songs")).andExpect(status().isOk());

        verify(browse).listPublished(NEWEST, 0);
    }

    @Test
    void rejectsAnUnknownLevelOrAnImpossiblePage() throws Exception {
        mockMvc.perform(get("/api/songs").param("level", "C1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("level must be A1, A2, B1 or B2"));
        for (String page : List.of("-1", "1001", "2147483647", "99999999999")) {
            mockMvc.perform(get("/api/songs").param("page", page)).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get("/api/songs").param("page", "1001"))
                .andExpect(jsonPath("$.detail").value("page must be between 0 and 1000"));

        verifyNoInteractions(browse);
    }
}
