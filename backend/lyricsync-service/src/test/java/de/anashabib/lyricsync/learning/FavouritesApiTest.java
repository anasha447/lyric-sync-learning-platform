package de.anashabib.lyricsync.learning;

import de.anashabib.lyricsync.TestLogin;
import de.anashabib.lyricsync.TestcontainersConfiguration;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FavouritesApiTest {

    private static final String FAVOURITES = "/api/favourites";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;

    private final UUID anna = UUID.randomUUID();
    private Song first;
    private Song second;

    @BeforeEach
    void twoSongs() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        UUID artist = artists.save(new Artist(null, "Chor " + tag)).id();
        first = songs.save(TestSongs.published(artist, "Erstes " + tag, CefrLevel.A1));
        second = songs.save(TestSongs.published(artist, "Zweites " + tag, CefrLevel.B1));
    }

    @Test
    void theNewestComesFirstWithEverythingForItsCard() throws Exception {
        send(put(path(first))).andExpect(status().isNoContent());
        send(put(path(second))).andExpect(status().isNoContent());
        send(put(path(first))).andExpect(status().isNoContent()); // again: it keeps its place

        send(get(FAVOURITES)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second.id().toString()))
                .andExpect(jsonPath("$[0].slug").value(second.slug().value()))
                .andExpect(jsonPath("$[0].title").value(second.title()))
                .andExpect(jsonPath("$[0].level").value("B1"))
                .andExpect(jsonPath("$[0].durationMs").value(second.durationMs()))
                .andExpect(jsonPath("$[0].coverUrl").isEmpty())
                .andExpect(jsonPath("$[1].id").value(first.id().toString()));
    }

    @Test
    void removingTwiceIsFine() throws Exception {
        send(put(path(first)));

        send(delete(path(first))).andExpect(status().isNoContent());
        send(delete(path(first))).andExpect(status().isNoContent());

        send(get(FAVOURITES)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aSongThatIsOfflineIsHiddenUntilItReturns() throws Exception {
        send(put(path(first)));

        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", first.id());
        send(get(FAVOURITES)).andExpect(jsonPath("$.length()").value(0));
        send(put(path(first))).andExpect(status().isNotFound());

        jdbc.update("UPDATE catalog.song SET status = 'PUBLISHED', published_at = now() WHERE id = ?", first.id());
        send(get(FAVOURITES)).andExpect(jsonPath("$[0].id").value(first.id().toString()));
    }

    @Test
    void everybodyHasTheirOwn() throws Exception {
        send(put(path(first)));

        UUID ben = UUID.randomUUID();
        mockMvc.perform(delete(path(first)).with(as(ben, "MEMBER"))).andExpect(status().isNoContent());
        mockMvc.perform(get(FAVOURITES).with(as(ben, "MEMBER"))).andExpect(jsonPath("$.length()").value(0));
        send(get(FAVOURITES)).andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get(FAVOURITES)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(path(first)).header("Origin", TestLogin.OUR_SITE)).andExpect(status().isUnauthorized());
        send(put(FAVOURITES + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private static String path(Song song) {
        return FAVOURITES + "/" + song.id();
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(as(anna, "MEMBER")));
    }
}
