package de.anashabib.lyricsync.catalog.domain.search;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SongSearchTest {

    @Test
    void aLevelIsNotAWordOfTheTitle() {
        SongSearch search = SongSearch.of("a2 Stille Nacht", null);

        assertThat(search.levels()).containsExactly(CefrLevel.A2);
        assertThat(search.words()).containsExactly("Stille", "Nacht");
        assertThat(search.text()).isEqualTo("Stille Nacht");
    }

    @Test
    void aLevelAloneIsEnough() {
        assertThat(SongSearch.of("B1", null).words()).isEmpty();
        assertThat(SongSearch.of("B1", null).isEmpty()).isFalse();
        assertThat(SongSearch.of("A1, A2", null).levels()).containsExactlyInAnyOrder(CefrLevel.A1, CefrLevel.A2);
    }

    @Test
    void theChosenLevelCountsUnlessAnotherOneIsTyped() {
        assertThat(SongSearch.of("Nacht", CefrLevel.B2).levels()).containsExactly(CefrLevel.B2);
        assertThat(SongSearch.of("Nacht A1", CefrLevel.B2).levels()).containsExactly(CefrLevel.A1);
    }

    @Test
    void onlyLettersAndNumbersCount() {
        assertThat(SongSearch.of("  Wie geht's? 99% _Luft_ ", null).words())
                .containsExactly("Wie", "geht", "s", "99", "Luft");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "%%%", "?!"})
    void nothingToSearchFor(String typed) {
        assertThat(SongSearch.of(typed, null).isEmpty()).isTrue();
        assertThat(SongSearch.of(typed, CefrLevel.A1).isEmpty()).isTrue();
    }

    @Test
    void aVeryLongTextIsCutToItsFirstWords() {
        assertThat(SongSearch.of("a b c d e f g h i j k l", null).words()).hasSize(8);
    }
}
