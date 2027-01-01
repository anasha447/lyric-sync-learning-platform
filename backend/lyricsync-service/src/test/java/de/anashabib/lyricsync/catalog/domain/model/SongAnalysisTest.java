package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static de.anashabib.lyricsync.catalog.domain.model.TestSongs.line;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SongAnalysisTest {

    private final Song song = TestSongs.draft(UUID.randomUUID(), List.of(line(0, 0, 5_000, "🎵 Ich rufe an")));

    @Test
    void aVerbThatDecidesACaseIsNamedLikeInTheDictionary() {
        Token found = new Token(0, "malst", 0, 5, "malsen", "VERB", Map.of(), null, null, null);
        CaseGroup herz = new CaseGroup(6, 15, "dein Herz", GrammarCase.AKKUSATIV, CaseRule.OBJECT, "malst");
        SongAnalysis analysis = new SongAnalysis(UUID.randomUUID(), UUID.randomUUID(), Map.of(0, List.of(found)), Map.of(0, List.of(herz)));

        assertThat(analysis.withTokens(Map.of(0, List.of(found))).casesByLine().get(0).getFirst().decidedBy()).isEqualTo("malst");
        assertThat(analysis.withTokens(Map.of(0, List.of(found.linkedTo(UUID.randomUUID(), "malen", null))))
                .casesByLine().get(0).getFirst().explanation()).isEqualTo("malen + Akkusativ");
    }

    @Test
    void acceptsTokensThatAreWhereTheySay() {
        assertThatCode(() -> analysis(0, word(0, "Ich", 3), half(1, "rufe", 7, 2), half(2, "an", 12, 1))
                .requireFits(song)).doesNotThrowAnyException();
    }

    @Test
    void refusesATokenThatIsSomewhereElse() {
        // counted in code points instead of Java's units: everything after the emoji is one off
        assertThatIllegalArgumentException().isThrownBy(() -> analysis(0, word(0, "Ich", 2)).requireFits(song))
                .withMessage("Line 0 doesn't have 'Ich' at 2");
        assertThatIllegalArgumentException().isThrownBy(() -> analysis(0, word(0, "anders", 12)).requireFits(song));
    }

    @Test
    void refusesALineTheSongDoesNotHave() {
        assertThatIllegalArgumentException().isThrownBy(() -> analysis(1, word(0, "Ich", 3)).requireFits(song))
                .withMessage("The song has no line 1");
    }

    @Test
    void refusesGapsInTheNumbering() {
        assertThatIllegalArgumentException().isThrownBy(() -> analysis(0, word(1, "Ich", 3)).requireFits(song));
    }

    @Test
    void refusesHalvesOfAVerbThatDoNotPointAtEachOther() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> analysis(0, word(0, "Ich", 3), half(1, "rufe", 7, 0)).requireFits(song))
                .withMessageContaining("'rufe' has no matching partner");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> analysis(0, half(0, "Ich", 3, 9)).requireFits(song));
    }

    private SongAnalysis analysis(int line, Token... tokens) {
        return new SongAnalysis(UUID.randomUUID(), UUID.randomUUID(), Map.of(line, List.of(tokens)));
    }

    private static Token word(int index, String text, int start) {
        return new Token(index, text, start, start + text.length(), text, "X", Map.of(), null, null, null);
    }

    private static Token half(int index, String text, int start, int partner) {
        return new Token(index, text, start, start + text.length(), text, "X", Map.of(), partner, "anrufen", null);
    }
}
