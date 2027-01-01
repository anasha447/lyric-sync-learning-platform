package de.anashabib.lyricsync;

import de.anashabib.lyricsync.learning.application.port.in.LearnerListUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase;
import de.anashabib.lyricsync.learning.application.port.in.FavouritesUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.CheckLyricsUseCase;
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
import de.anashabib.lyricsync.learning.application.port.in.ExportUseCase;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ProgressUseCase;
import de.anashabib.lyricsync.learning.application.port.in.ReviewsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.SavedWordsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.WeekUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.CountListenUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.StatisticsUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static de.anashabib.lyricsync.TestLogin.as;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The identity-service is down before we ever got its keys. */
@WebMvcTest
@Import(WebSecurityConfig.class)
@TestPropertySource(properties = "app.login.keys-url=http://localhost:1/nobody-listens-here")
class WebSecurityWithoutKeysTest {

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
    void nobodyGetsInAndTheAnswerSaysToTryAgain() throws Exception {
        mockMvc.perform(get("/api/me/learner").with(as(UUID.randomUUID(), "MEMBER")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "5"))
                .andExpect(jsonPath("$.title").value("Login unavailable"));
        verifyNoInteractions(learners);
    }

    @Test
    void songsStillWork() throws Exception {
        when(browse.listPublished(any(), anyInt())).thenReturn(new SongPage(List.of(), 0, 0, 0));

        mockMvc.perform(get("/api/songs").with(as(UUID.randomUUID(), "MEMBER"))).andExpect(status().isOk());
    }
}
