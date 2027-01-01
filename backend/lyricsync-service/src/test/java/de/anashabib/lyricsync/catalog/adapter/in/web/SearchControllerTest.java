package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.application.port.in.SearchSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSearchResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@AutoConfigureMockMvc(addFilters = false) // who may ask is tested in WebSecurityTest
@TestPropertySource(properties = "app.storage.public-base-url=https://media.example.org/")
class SearchControllerTest {

    private static final SongSummary MOON = new SongSummary(new UUID(0, 1), "guter-mond", "Guter Mond", "Traditional", CefrLevel.A2, 60_000, null, List.of());

    @Autowired MockMvc mockMvc;
    @MockitoBean SearchSongsUseCase search;

    /** The contract with the web app (PROJECT_SPEC 7.12). */
    @Test
    void answersWithAPageOfSongsThatCachesMayShare() throws Exception {
        when(search.search("mond", CefrLevel.A2, 1)).thenReturn(new SongSearchResult(new SongPage<>(List.of(MOON), 1, 20, 21), List.of()));

        mockMvc.perform(get("/api/search").param("q", "mond").param("level", "A2").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("public")))
                .andExpect(header().string("Cache-Tag", "library"))
                .andExpect(content().json("""
                        {"items": [{"id": "00000000-0000-0000-0000-000000000001", "slug": "guter-mond", "title": "Guter Mond",
                                    "artist": "Traditional", "level": "A2", "durationMs": 60000, "coverUrl": null, "categories": []}],
                         "page": 1, "size": 20, "totalItems": 21, "totalPages": 2, "similar": []}""", JsonCompareMode.STRICT));
    }

    @Test
    void showsSimilarSongsWhenNothingWasFound() throws Exception {
        when(search.search("mont", null, 0)).thenReturn(new SongSearchResult(new SongPage<>(List.of(), 0, 20, 0), List.of(MOON)));

        mockMvc.perform(get("/api/search").param("q", "mont"))
                .andExpect(content().json("{\"items\": [], \"totalItems\": 0, \"similar\": [{\"title\": \"Guter Mond\"}]}"));
    }

    @Test
    void refusesWhatIsNoSearch() throws Exception {
        mockMvc.perform(get("/api/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/search").param("q", "  ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/search").param("q", "x".repeat(81))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/search").param("q", "mond").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/search").param("q", "mond").param("level", "C1")).andExpect(status().isBadRequest());
        verifyNoInteractions(search);
    }
}
