package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.ArrayList;
import java.util.Random;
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
            word = word.answer(Recall.KNOWN, day);
            breaks.add(day.until(word.dueOn(), java.time.temporal.ChronoUnit.DAYS));
        }

        assertThat(breaks).containsExactly(3L, 7L, 14L, 30L);
        assertThat(word.learned()).isFalse();
        assertThat(word.answer(Recall.KNOWN, word.dueOn()).learned()).isTrue();
    }

    @Test
    void notYetComesBackTomorrowAndStartsAgain() {
        ReviewProgress word = new ReviewProgress(3, TODAY).answer(Recall.MISSED, TODAY);

        assertThat(word).isEqualTo(new ReviewProgress(0, TODAY.plusDays(1)));
        assertThat(word.daysIfKnown()).isEqualTo(3);
    }

    @Test
    void aHintKeepsTheBreakAsLongAsItWas() {
        assertThat(new ReviewProgress(0, TODAY).answer(Recall.HELPED, TODAY)).isEqualTo(new ReviewProgress(0, TODAY.plusDays(1)));
        assertThat(new ReviewProgress(1, TODAY).answer(Recall.HELPED, TODAY)).isEqualTo(new ReviewProgress(1, TODAY.plusDays(3)));
        assertThat(new ReviewProgress(4, TODAY).answer(Recall.HELPED, TODAY)).isEqualTo(new ReviewProgress(4, TODAY.plusDays(30)));
    }

    @Test
    void aWordIsDueFromItsDayOnUntilItIsLearned() {
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY)).isTrue();
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY.plusDays(9))).isTrue();
        assertThat(new ReviewProgress(1, TODAY).isDue(TODAY.minusDays(1))).isFalse();
        assertThat(new ReviewProgress(5, null).isDue(TODAY)).isFalse();
    }

    @Test
    void songsTakeTurnsAndNeverGiveAWordTwice() {
        UUID line = UUID.randomUUID(), both = UUID.randomUUID(), known = UUID.randomUUID();
        List<HeardWord> first = new ArrayList<>(List.of(new HeardWord(both, line), new HeardWord(both, line), new HeardWord(known, line)));
        List<HeardWord> second = new ArrayList<>(List.of(new HeardWord(both, line)));
        for (int i = 0; i < 9; i++) {
            first.add(new HeardWord(UUID.randomUUID(), line));
            second.add(new HeardWord(UUID.randomUUID(), line));
        }
        HeardWord.Song one = new HeardWord.Song(UUID.randomUUID(), 5, first), two = new HeardWord.Song(UUID.randomUUID(), 1, second);

        for (int seed = 0; seed < 200; seed++) {
            var picked = HeardWord.mixed(List.of(one, two), Set.of(known), 5, new Random(seed));
            assertThat(picked.get(one.id())).hasSize(4); // the second song can give only one more
            assertThat(picked.get(two.id())).hasSize(1);
            assertThat(picked.values().stream().flatMap(List::stream).map(HeardWord::entryId)).doesNotHaveDuplicates().doesNotContain(known);
        }
        assertThat(HeardWord.mixed(List.of(one), Set.of(), 0, new Random()).get(one.id())).isEmpty();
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
