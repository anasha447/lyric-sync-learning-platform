package de.anashabib.lyricsync.learning;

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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ContinueListeningApiTest {

    private static final String LIST = "/api/continue-listening";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SongRepositoryPort songs;
    @Autowired ArtistRepositoryPort artists;

    private final UUID anna = UUID.randomUUID();
    private final String tag = UUID.randomUUID().toString().substring(0, 8);
    private UUID artist;
    private Song first;
    private Song second;

    @BeforeEach
    void twoSongs() {
        artist = artists.save(new Artist(null, "Chor " + tag)).id();
        first = song("Erstes");
        second = song("Zweites");
    }

    @Test
    void theLastPlayedComesFirstWithThePlaceWhereItStopped() throws Exception {
        play(first, 1000);
        play(second, 2000);
        play(first, 3000);

        send(get(LIST)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].song.id").value(first.id().toString()))
                .andExpect(jsonPath("$[0].song.title").value(first.title()))
                .andExpect(jsonPath("$[0].positionMs").value(3000))
                .andExpect(jsonPath("$[1].song.id").value(second.id().toString()));
    }

    @Test
    void theEleventhSongDeletesTheOneFromLongestAgo() throws Exception {
        play(first, 1000);
        play(second, 1000);
        for (int i = 0; i < 9; i++) {
            play(song("Lied " + i), 1000);
        }

        send(get(LIST)).andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[9].song.id").value(second.id().toString()));
        assertThat(rows(first)).isZero(); // not only hidden

        play(first, 0); // forgotten isn't removed: it may come back at once
        send(get(LIST)).andExpect(jsonPath("$[0].song.id").value(first.id().toString())).andExpect(jsonPath("$[0].positionMs").value(0));
    }

    @Test
    void aCompletedSongLeavesAndStaysAway() throws Exception {
        play(first, 1000);

        send(post("/api/progress/songs/" + first.id() + "/complete")).andExpect(status().isNoContent());
        play(first, 2000);

        send(get(LIST)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aRemovedSongComesBackOnlyWhenPlayedADayLater() throws Exception {
        play(first, 1000);
        send(delete(path(first))).andExpect(status().isNoContent());
        send(delete(path(first))).andExpect(status().isNoContent());

        removedHoursAgo(23);
        play(first, 2000);
        send(get(LIST)).andExpect(jsonPath("$.length()").value(0));

        removedHoursAgo(24);
        send(get(LIST)).andExpect(jsonPath("$.length()").value(0)); // not by itself
        play(first, 3000);
        send(get(LIST)).andExpect(jsonPath("$[0].positionMs").value(3000));
    }

    @Test
    void removingCanBeUndone() throws Exception {
        play(first, 1000);
        send(delete(path(first)));

        send(delete(path(first) + "/removal")).andExpect(status().isNoContent());

        send(get(LIST)).andExpect(jsonPath("$[0].positionMs").value(1000));
    }

    @Test
    void everybodyHasTheirOwn() throws Exception {
        play(first, 1000);

        UUID ben = UUID.randomUUID();
        mockMvc.perform(delete(path(first)).with(as(ben, "MEMBER"))).andExpect(status().isNoContent());
        mockMvc.perform(get(LIST).with(as(ben, "MEMBER"))).andExpect(jsonPath("$.length()").value(0));
        send(get(LIST)).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get(LIST)).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAPlaceInsideASongFromTheLibrary() throws Exception {
        send(at(path(first), "{\"positionMs\": -1}")).andExpect(status().isBadRequest());
        send(at(path(first), "{\"positionMs\": " + (first.durationMs() + 1) + "}")).andExpect(status().isBadRequest());
        send(at(path(first), "{}")).andExpect(status().isBadRequest());
        send(at(LIST + "/" + UUID.randomUUID(), "{\"positionMs\": 0}")).andExpect(status().isNotFound());

        play(first, 1000);
        jdbc.update("UPDATE catalog.song SET status = 'READY_FOR_REVIEW', published_at = NULL WHERE id = ?", first.id());
        send(get(LIST)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aGuestsListMovesToTheAccount() throws Exception {
        String unknown = UUID.randomUUID().toString();
        send(post("/api/me/guest-import").contentType(MediaType.APPLICATION_JSON).content("""
                {"completedSongs": ["%s"], "startedSongs": [
                  {"songId": "%s", "positionMs": 1000, "playedAt": "2026-12-01T10:00:00Z"},
                  {"songId": "%s", "positionMs": 99999999, "playedAt": "2999-01-01T10:00:00Z"},
                  {"songId": "%s", "positionMs": 1000, "playedAt": "2026-12-02T10:00:00Z"}, {}, null]}
                """.formatted(first.id(), first.id(), second.id(), unknown))).andExpect(status().isOk());

        send(get(LIST)).andExpect(jsonPath("$.length()").value(1)) // the first one is completed
                .andExpect(jsonPath("$[0].song.id").value(second.id().toString()))
                .andExpect(jsonPath("$[0].positionMs").value(second.durationMs()));
        assertThat(jdbc.queryForObject("SELECT played_at <= now() FROM learning.started_song WHERE learner_id = ?", Boolean.class, anna)).isTrue();
    }

    private Song song(String title) {
        return songs.save(TestSongs.published(artist, title + " " + tag, CefrLevel.A1));
    }

    private void play(Song song, int positionMs) throws Exception {
        send(at(path(song), "{\"positionMs\": " + positionMs + "}")).andExpect(status().isNoContent());
    }

    private void removedHoursAgo(int hours) {
        jdbc.update("UPDATE learning.started_song SET removed_at = now() - make_interval(hours => ?) WHERE learner_id = ?", hours, anna);
    }

    private int rows(Song song) {
        return jdbc.queryForObject("SELECT count(*) FROM learning.started_song WHERE learner_id = ? AND song_id = ?", Integer.class, anna, song.id());
    }

    private static MockHttpServletRequestBuilder at(String path, String json) {
        return put(path).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private static String path(Song song) {
        return LIST + "/" + song.id();
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(as(anna, "MEMBER")));
    }
}
