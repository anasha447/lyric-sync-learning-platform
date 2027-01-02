package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.WordKind;
import de.anashabib.lyricsync.learning.domain.model.enums.WordOrder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WordSearchTest {

    @ParameterizedTest
    @ValueSource(strings = {"Straße", "strasse", "STRA", "die Straße", "die stra", " street ", "road", ""})
    void findsAWordInBothLanguages(String text) {
        assertThat(search(text).finds(WordKind.DIE, "Straße", List.of("street", "road"))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Tür", "tur", "tuer"})
    void needsNoUmlautKeys(String text) {
        assertThat(search(text).finds(WordKind.DIE, "Tür", List.of("door"))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"der Straße", "house", "Straßen"})
    void leavesOutWhatDoesNotFit(String text) {
        assertThat(search(text).finds(WordKind.DIE, "Straße", List.of("street"))).isFalse();
    }

    @Test
    void aVerbHasNoArticle() {
        assertThat(search("verb").finds(WordKind.VERB, "gehen", List.of("to go"))).isFalse();
    }

    @Test
    void aKindAndATextCountTogether() {
        WordSearch search = new WordSearch("st", WordKind.DIE, WordOrder.NEWEST);

        assertThat(search.finds(WordKind.DIE, "Stadt", List.of("city"))).isTrue();
        assertThat(search.finds(WordKind.DER, "Stern", List.of("star"))).isFalse();
        assertThat(search.finds(WordKind.DIE, "Nacht", List.of("night"))).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"NOUN,MASCULINE,DER", "NOUN,FEMININE,DIE", "NOUN,NEUTER,DAS", "NOUN,,OTHER", "VERB,,VERB", "ADJECTIVE,,OTHER",
            "PROPER_NOUN,FEMININE,OTHER"})
    void everyWordHasAKind(String partOfSpeech, String gender, WordKind kind) {
        assertThat(WordKind.of(partOfSpeech, gender)).isEqualTo(kind);
    }

    private static WordSearch search(String text) {
        return new WordSearch(text, null, WordOrder.NEWEST);
    }
}
