package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort.StoredCase;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Line;
import de.anashabib.lyricsync.catalog.application.port.out.SecondOpinionPort.Words;
import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.TestSongs;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaseReviewerTest {

    // "Erste Zeile", as if "Erste" were a preposition
    private static final CaseGroup GROUP =
            new CaseGroup(0, 11, "Erste Zeile", GrammarCase.AKKUSATIV, CaseRule.PREPOSITION, "Erste");

    private final CaseRepositoryPort cases = mock(CaseRepositoryPort.class);
    private final SecondOpinionPort ai = mock(SecondOpinionPort.class);
    private final CaseReviewer reviewer = new CaseReviewer(cases, ai);
    private final Song song = TestSongs.readyForReview(UUID.randomUUID(), "Lied", CefrLevel.A2);
    private final SongAnalysis analysis = new SongAnalysis(song.id(), UUID.randomUUID(), Map.of(), Map.of(0, List.of(GROUP)));

    @Test
    void asksWithoutThePreposition() {
        when(ai.ask(any())).thenReturn(List.of(List.of(SecondOpinion.DATIV)));

        SongAnalysis reviewed = reviewer.review(song, analysis);

        verify(ai).ask(List.of(new Line("Erste Zeile", List.of(new Words(6, 11)))));
        assertThat(reviewed.casesByLine().get(0)).containsExactly(GROUP.with(SecondOpinion.DATIV));
    }

    @Test
    void asksOnlyOnceAboutTheSameWords() {
        when(cases.findBySong(song.id())).thenReturn(Map.of(0, List.of(
                new StoredCase(UUID.randomUUID(), GROUP.with(SecondOpinion.AKKUSATIV), null))));

        assertThat(reviewer.review(song, analysis).casesByLine().get(0)).containsExactly(GROUP.with(SecondOpinion.AKKUSATIV));
        verify(ai, never()).ask(any());
    }
}
