package de.anashabib.lyricsync.catalog.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FittingMeaningsTest {

    private static final List<String> ZUSAMMENBRINGEN =
            List.of("to collect", "to muster", "to manage, to achieve", "to bring together");

    @Test
    void theMeaningOfTheLineComesFirstAndTheOthersKeepTheirOrder() {
        assertThat(FittingMeanings.choose(ZUSAMMENBRINGEN, "What brought us together?"))
                .containsExactly("to bring together", "to collect", "to muster");
    }

    @Test
    void withoutAMatchOrATranslationTheDictionaryDecides() {
        List<String> firstThree = ZUSAMMENBRINGEN.subList(0, 3);
        assertThat(FittingMeanings.choose(ZUSAMMENBRINGEN, "Good morning")).isEqualTo(firstThree);
        assertThat(FittingMeanings.choose(ZUSAMMENBRINGEN, null)).isEqualTo(firstThree);
        assertThat(FittingMeanings.choose(List.of("only one"), "one")).containsExactly("only one");
        assertThat(FittingMeanings.choose(List.of(), "nothing")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "to remain # to stay; to remain in a place | She stays here          | to stay; to remain in a place",
            "to hear (speech) # to understand, to take | I understood you        | to understand, to take",
            "to walk # to run                          | We were running         | to run",
            "to go, to walk # to be going              | I am going home         | to go, to walk",
            "to go # to be (on); to be paid for        | The light is green      | to go",
            "forms the perfect tense # to be           | Everything’s fine       | to be",
            "to sleep # to sleep on something          | I sleep on the floor    | to sleep",
            "project # plan (way of procedure)         | That is my plan         | plan (way of procedure)",
            "to fetch # to lead (someone home)         | Take someone home       | to fetch",
    })
    void comparesWordsInEveryForm(String meanings, String translation, String first) {
        assertThat(FittingMeanings.choose(List.of(meanings.split(" # ")), translation)).first().isEqualTo(first);
    }

    @Test
    void longNotesAreLeftOutAndShortOnesStay() {
        assertThat(FittingMeanings.shorten(List.of(
                "to be missing [with dative ‘to someone’ and an (+ dative) ‘of something’] (idiomatically translated)",
                "slice (e.g. of bread)", "also, too (in addition to whatever has been listed), as well")))
                .containsExactly("to be missing (idiomatically translated)", "slice (e.g. of bread)", "also, too, as well");
    }

    @Test
    void aNoteStaysIfTheMeaningNeedsIt() {
        List<String> unclear = List.of("speech (a certain style of speaking, for example in public)",
                "speech (faculty of uttering articulate sounds or words)", "(indicates that something is unreasonable)");
        assertThat(FittingMeanings.shorten(unclear)).isEqualTo(unclear);
        assertThat(FittingMeanings.shorten(List.of("broken (a bracket that nobody ever closed again")))
                .containsExactly("broken (a bracket that nobody ever closed again");
    }
}
