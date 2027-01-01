package de.anashabib.lyricsync.statistics.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SearchedTextTest {

    @Test
    void capitalsSpacesAndSignsDoNotMatter() {
        assertThat(SearchedText.of("  Guter   MOND! ")).contains(new SearchedText("guter mond"));
        assertThat(SearchedText.of("Gru\u0308\u00dfe")).isEqualTo(SearchedText.of("gr\u00fc\u00dfe")); // ü as two signs and as one
    }

    @ParameterizedTest
    @ValueSource(strings = {"anna@example.com", "@anna", "0170 1234567", "+49 (30) 12-34-56", "a", " ! ", "..."})
    void privateOrEmptyTextsAreNotKept(String typed) {
        assertThat(SearchedText.of(typed)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"99 luftballons", "a2", "sommer 1999", "du"})
    void ordinaryTextsAreKept(String typed) {
        assertThat(SearchedText.of(typed)).contains(new SearchedText(typed));
    }
}
