package de.anashabib.lyricsync;

import de.anashabib.lyricsync.learning.application.port.in.LearnerListUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase;
import de.anashabib.lyricsync.learning.application.port.in.FavouritesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseCategoriesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.CheckCasesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.CheckWordsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.EditSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.IngestSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageCategoriesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.SearchSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSearchResult;
import de.anashabib.lyricsync.learning.application.port.in.ExportUseCase;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ProgressUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ReviewsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.SavedWordsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.WeekUseCase;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.statistics.application.port.in.CountListenUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.StatisticsUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static de.anashabib.lyricsync.TestLogin.as;
import static de.anashabib.lyricsync.TestLogin.token;
import static de.anashabib.lyricsync.TestLogin.with;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The real filters and real signatures, without a database. */
@WebMvcTest
@Import(WebSecurityConfig.class)
class WebSecurityTest {

    private static final UUID ACCOUNT = UUID.randomUUID();
    private static final String SONG = "/api/admin/songs/" + UUID.randomUUID();

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("app.login.keys-url", TestLogin::keysUrl);
    }

    @Autowired MockMvc mockMvc;
    @MockitoBean BrowseSongsUseCase browse;
    @MockitoBean SearchSongsUseCase search;
    @MockitoBean BrowseCategoriesUseCase categories;
    @MockitoBean ManageCategoriesUseCase manageCategories;
    @MockitoBean IngestSongUseCase ingest;
    @MockitoBean ManageSongUseCase manage;
    @MockitoBean EditSongUseCase edit;
    @MockitoBean CheckWordsUseCase words;
    @MockitoBean CheckCasesUseCase cases;
    @MockitoBean CheckLyricsUseCase lyrics;
    @MockitoBean CountListenUseCase listens;
    @MockitoBean CountSearchUseCase searches;
    @MockitoBean StatisticsUseCase statistics;
    @MockitoBean LearnerUseCase learners;
    @MockitoBean ExportUseCase exports;
    @MockitoBean SavedWordsUseCase savedWords;
    @MockitoBean ReviewsUseCase reviews;
    @MockitoBean WeekUseCase week;
    @MockitoBean ProgressUseCase progress;
    @MockitoBean ContinueListeningUseCase continueListening;
    @MockitoBean FavouritesUseCase favourites;
    @MockitoBean LearnerListUseCase learnerList;

    @Test
    void songsNeedNoLoginAndStayCacheable() throws Exception {
        when(browse.listPublished(any(), anyInt())).thenReturn(new SongPage(List.of(), 0, 0, 0));

        mockMvc.perform(get("/api/songs"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("public")))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void anOldLoginDoesNotCloseThePublicSongs() throws Exception {
        when(browse.listPublished(any(), anyInt())).thenReturn(new SongPage(List.of(), 0, 0, 0));

        mockMvc.perform(get("/api/songs").with(with(expired()))).andExpect(status().isOk());

        when(search.search(any(), any(), anyInt())).thenReturn(new SongSearchResult(new SongPage(List.of(), 0, 20, 0), List.of()));
        mockMvc.perform(get("/api/search?q=mond")).andExpect(status().isOk());
        mockMvc.perform(get("/api/search?q=mond").with(with(expired()))).andExpect(status().isOk());

        mockMvc.perform(get("/api/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/api/categories").with(with(expired()))).andExpect(status().isOk());
        mockMvc.perform(get("/api/categories/before-sleep").with(with(expired()))).andExpect(status().isNotFound());
    }

    @Test
    void aListenIsCountedForGuestsButOnlyFromOurSite() throws Exception {
        String json = "{\"songId\": \"" + UUID.randomUUID() + "\", \"listened\": true}";
        when(listens.count(any())).thenReturn(true);

        mockMvc.perform(post("/api/listens").contentType("application/json").content(json).header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(listens);
        mockMvc.perform(post("/api/listens").contentType("application/json").content(json).header("Origin", TestLogin.OUR_SITE))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/listens").contentType("application/json").content(json).with(with(expired())))
                .andExpect(status().isNoContent());
    }

    static Stream<HttpMethod> methods() {
        return Stream.of(HttpMethod.GET, HttpMethod.POST, HttpMethod.PATCH, HttpMethod.PUT, HttpMethod.DELETE);
    }

    @ParameterizedTest
    @MethodSource("methods")
    void theAdminAreaIsOnlyForAdmins(HttpMethod method) throws Exception {
        for (String path : List.of("/api/admin/songs", "/api/admin/categories", SONG + "/categories", SONG, SONG + "/publish", "/api/admin/statistics/songs", "/api/admin/statistics/words", "/api/admin/learners",
                "/api/admin/not/built/yet", "/api/admin")) {
            mockMvc.perform(request(method, path).header("Origin", TestLogin.OUR_SITE))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentType("application/problem+json"))
                    .andExpect(jsonPath("$.title").value("Not signed in"));
            mockMvc.perform(request(method, path).with(as(ACCOUNT, "MEMBER")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Not allowed"));
        }
        verifyNoInteractions(ingest, manage, statistics);
    }

    @Test
    void anAdminGetsThrough() throws Exception {
        when(manage.find(any())).thenReturn(Optional.empty());

        mockMvc.perform(get(SONG).with(as(ACCOUNT, "ADMIN"))).andExpect(status().isNotFound());
    }

    static Stream<String> badTokens() {
        String good = token(ACCOUNT, "ADMIN");
        return Stream.of(
                "nonsense",
                good.substring(0, good.length() - 8) + "AAAAAAAA",
                expired(),
                token(ACCOUNT, "ADMIN", claims -> claims.issuer("somebody-else"), TestLogin.ourKey()),
                token(ACCOUNT, "ADMIN", claims -> claims.audience("another-app"), TestLogin.ourKey()),
                token(ACCOUNT, "ADMIN", claims -> claims.audience((String) null), TestLogin.ourKey()),
                token(ACCOUNT, "ADMIN", claims -> claims, TestLogin.newKey()),
                // "alg": "none": a token that says it needs no signature
                new PlainJWT(new JWTClaimsSet.Builder().issuer("lyricsync-identity").audience("lyricsync").subject(ACCOUNT.toString())
                        .claim("role", "ADMIN").expirationTime(Date.from(Instant.now().plusSeconds(900))).build()).serialize());
    }

    @ParameterizedTest
    @MethodSource("badTokens")
    void aTokenThatIsNotOursOrTooOldOpensNothing(String token) throws Exception {
        mockMvc.perform(get(SONG).with(with(token))).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me/learner").with(with(token))).andExpect(status().isUnauthorized());
        verifyNoInteractions(manage, learners);
    }

    @Test
    void aTokenCountsOnlyInTheCookie() throws Exception {
        mockMvc.perform(get(SONG).header("Authorization", "Bearer " + token(ACCOUNT, "ADMIN"))).andExpect(status().isUnauthorized());
    }

    @Test
    void anotherWebsiteCanNotActForSomebody() throws Exception {
        for (String origin : List.of("https://evil.example", "http://localhost.evil.example", "null")) {
            mockMvc.perform(post(SONG + "/publish").cookie(cookie("ADMIN")).header("Origin", origin))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Foreign origin"));
        }
        mockMvc.perform(patch("/api/me/learner").cookie(cookie("MEMBER")).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(manage, learners);
    }

    @Test
    void aLearnersAnswersAreNeverKeptByACache() throws Exception {
        when(learners.get(ACCOUNT)).thenReturn(Learner.create(ACCOUNT, Instant.now()));

        mockMvc.perform(get("/api/me/learner").with(as(ACCOUNT, "MEMBER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"));
        mockMvc.perform(get("/api/me/learner"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "private, no-store"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/new-thing", "/api/songs/a/b", "/something", "/"})
    void anAddressNobodyOpenedIsClosed(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(path).with(as(ACCOUNT, "MEMBER"))).andExpect(status().is4xxClientError());
    }

    private static jakarta.servlet.http.Cookie cookie(String role) {
        return new jakarta.servlet.http.Cookie("access_token", token(ACCOUNT, role));
    }

    private static String expired() {
        Instant past = Instant.now().minusSeconds(3600);
        return token(ACCOUNT, "ADMIN", claims -> claims.issueTime(Date.from(past)).expirationTime(Date.from(past.plusSeconds(900))),
                TestLogin.ourKey());
    }
}
