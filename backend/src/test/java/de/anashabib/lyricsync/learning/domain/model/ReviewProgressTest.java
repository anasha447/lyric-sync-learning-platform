package de.anashabib.lyricsync.learning.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewProgressTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    @Test
    void theBreakGrowsUntilTheWordIsLearned() {
        ReviewProgress word = ReviewProgress.start(TODAY);
        List<Long> breaks = new ArrayList<>();
        while (word.daysIfKnown() != null) {
            LocalDate day = word.dueOn();
            word = word.answer(true, day);
            breaks.add(day.until(word.dueOn(), java.time.temporal.ChronoUnit.DAYS));
        }

        assertThat(breaks).containsExactly(3L, 7L, 14L, 30L);
        assertThat(word.learned()).isFalse();
        assertThat(word.answer(true, word.dueOn()).learned()).isTrue();
    }

    @Test
    void notYetComesBackTomorrowAndStartsAgain() {
        ReviewProgress word = new ReviewProgress(3, TODAY).answer(false, TODAY);

        assertThat(word).isEqualTo(new ReviewProgress(0, TODAY.plusDays(1)));
        assertThat(word.daysIfKnown()).isEqualTo(3);
    }

    @Test
    void aWordIsDueFromItsDayOnUntilItIsLearned() {
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY)).isTrue();
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY.plusDays(9))).isTrue();
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY.minusDays(1))).isFalse();
        assertThat(new ReviewProgress(5, null).isDue(TODAY)).isFalse();
    }

    @Test
    void aSongGivesTheWordsItRepeatsMostWithTheirFirstLine() {
        UUID tree = UUID.randomUUID(), go = UUID.randomUUID(), heart = UUID.randomUUID(), had = UUID.randomUUID();
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();
        List<HeardWord> song = List.of(new HeardWord(tree, one), new HeardWord(had, one), new HeardWord(go, one),
                new HeardWord(had, two), new HeardWord(go, two), new HeardWord(heart, two));

        assertThat(HeardWord.mostRepeated(song, Set.of(had), 2)).containsExactly(new HeardWord(go, one), new HeardWord(tree, one));
        assertThat(HeardWord.mostRepeated(song, Set.of(), -1)).isEmpty();
    }

    @Test
    void theLinesOfAWordTakeTurns() {
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();
        List<UUID> turns = List.of(0, 1, 2).stream()
                .map(reviews -> new ReviewCard(one, one, ReviewProgress.start(TODAY), true, List.of(one, two), reviews).lineFrom(List.of(one, two)))
                .toList();

        assertThat(turns).containsExactly(one, two, one);
    }
}
