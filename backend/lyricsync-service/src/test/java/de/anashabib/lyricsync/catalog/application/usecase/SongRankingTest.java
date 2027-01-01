package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.SongScores;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SongRankingTest {

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3);

    private final PublishedSongs published = mock(PublishedSongs.class);

    @Test
    void threeSongsWithThreeListensAreEnough() {
        allPublished();

        assertThat(listens(Map.of(A, 3L, B, 3L, C, 5L)).available())
                .containsExactly(SongOrder.LATEST, SongOrder.MOST_LISTENED, SongOrder.MOST_FAVOURITED, SongOrder.SHORTEST);
        assertThat(listens(Map.of(A, 90L, B, 90L)).available()).doesNotContain(SongOrder.MOST_LISTENED);
        assertThat(listens(Map.of(A, 90L, B, 90L, C, 2L)).available()).doesNotContain(SongOrder.MOST_LISTENED);
    }

    @Test
    void songsThatAreOfflineDoNotCount() {
        when(published.among(any())).thenReturn(new HashSet<>(List.of(A, B)));

        assertThat(listens(Map.of(A, 9L, B, 9L, C, 9L)).available()).doesNotContain(SongOrder.MOST_LISTENED);
    }

    @Test
    void onlyAnOrderThatCountsHasNumbers() {
        SongRanking ranking = listens(Map.of(A, 4L));

        assertThat(ranking.scoresFor(SongOrder.MOST_LISTENED)).containsExactly(Map.entry(A, 4L));
        assertThat(ranking.scoresFor(SongOrder.LATEST)).isEmpty();
    }

    private void allPublished() {
        when(published.among(any())).thenAnswer(asked -> new HashSet<>(asked.<Collection<UUID>>getArgument(0)));
    }

    private SongRanking listens(Map<UUID, Long> scores) {
        return new SongRanking(List.of(new SongScores() {
            @Override
            public SongOrder order() {
                return SongOrder.MOST_LISTENED;
            }

            @Override
            public Map<UUID, Long> scores() {
                return scores;
            }
        }), published);
    }
}
