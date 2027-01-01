package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.SongSearchPort;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.search.SongSearch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchSongsServiceTest {

    private static final SongSummary MOON = new SongSummary(UUID.randomUUID(), "guter-mond", "Guter Mond", "Traditional", CefrLevel.A2, 60_000, null, List.of());

    private final SongSearchPort songs = mock(SongSearchPort.class);
    private final SearchSongsService service = new SearchSongsService(songs);

    @Test
    void suggestsNothingWhenSongsWereFound() {
        finds(List.of(MOON), 1);

        var result = service.search("mond", null, 0);

        assertThat(result.songs().items()).containsExactly(MOON);
        assertThat(result.similar()).isEmpty();
        verify(songs, never()).similarTo(any(), anyInt());
    }

    @Test
    void suggestsSimilarSongsOfEveryLevelWhenNothingWasFound() {
        finds(List.of(), 0);
        when(songs.similarTo(eq("mont"), anyInt())).thenReturn(List.of(MOON));

        assertThat(service.search("mont B2", null, 0).similar()).containsExactly(MOON);
    }

    @Test
    void aPageBehindTheLastOneIsNoTypingMistake() {
        finds(List.of(), 3);

        assertThat(service.search("mond", null, 7).similar()).isEmpty();
        verify(songs, never()).similarTo(any(), anyInt());
    }

    @Test
    void aLevelWithoutSongsHasNothingSimilar() {
        finds(List.of(), 0);

        assertThat(service.search("B2", null, 0).similar()).isEmpty();
        verify(songs, never()).similarTo(any(), anyInt());
    }

    @Test
    void withoutLettersNobodyAsksTheDatabase() {
        assertThat(service.search("?!", null, 0).songs().items()).isEmpty();
        verifyNoInteractions(songs);
    }

    private void finds(List<SongSummary> items, int total) {
        when(songs.find(any(SongSearch.class), anyInt(), anyInt())).thenReturn(new SongPage<>(items, 0, 20, total));
    }
}
