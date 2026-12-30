package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LearnerTest {

    private static final LearnerChange NOTHING = new LearnerChange(null, null, null, null, null, null, null, null);
    private final Learner fresh = Learner.create(UUID.randomUUID(), Instant.now());

    @Test
    void whatIsNotSentStaysAsItIs() {
        Learner anna = fresh.with(new LearnerChange("Anna", CefrLevel.A2, Set.of(LearningReason.WORK), 20, "Europe/Berlin", 0.75, false,
                Set.of("press-and-hold")));

        assertThat(anna.with(NOTHING)).isEqualTo(anna);
    }

    @Test
    void aNameIsTrimmedAndAnEmptyOneRemovesIt() {
        Learner anna = fresh.with(name("  Anna  "));

        assertThat(anna.displayName()).isEqualTo("Anna");
        assertThat(anna.with(name("  ")).displayName()).isNull();
    }

    @Test
    void anEmojiCountsAsOneCharacter() {
        assertThat(fresh.with(name("🎵".repeat(30))).displayName()).hasSize(60);
    }

    @Test
    void aHintCanNotBeUnseen() {
        Learner seen = fresh.with(hints("press-and-hold")).with(hints("colours"));

        assertThat(seen.with(new LearnerChange(null, null, null, null, null, null, null, Set.of())).hintsSeen())
                .containsExactlyInAnyOrder("press-and-hold", "colours");
    }

    @Test
    void nullsInsideAListAreSkipped() {
        var reasons = new HashSet<>(Arrays.asList(LearningReason.WORK, null));

        assertThat(fresh.with(new LearnerChange(null, null, reasons, null, null, null, null, null)).learningReasons())
                .containsExactly(LearningReason.WORK);
    }

    static Stream<LearnerChange> impossible() {
        return Stream.of(
                name("a".repeat(31)), name("An\nna"),
                new LearnerChange(null, null, null, 15, null, null, null, null),
                new LearnerChange(null, null, null, null, "Berlin", null, null, null),
                new LearnerChange(null, null, null, null, null, 0.4, null, null),
                new LearnerChange(null, null, null, null, null, 1.1, null, null),
                new LearnerChange(null, null, null, null, null, Double.NaN, null, null),
                hints("<script>"),
                new LearnerChange(null, null, null, null, null, null, null,
                        IntStream.range(0, 51).mapToObj(i -> "h" + "-".repeat(i % 39) + (char) ('a' + i % 26)).collect(Collectors.toSet())));
    }

    @ParameterizedTest
    @MethodSource("impossible")
    void impossibleValuesAreRefused(LearnerChange change) {
        assertThatThrownBy(() -> fresh.with(change)).isInstanceOf(InvalidLearnerException.class);
    }

    @Test
    void theGuestsAnswersFillWhatIsStillEmpty() {
        Learner merged = fresh.withGuestAnswers(new LearnerChange("Anna", CefrLevel.A2, Set.of(LearningReason.MOVING), 30,
                "Europe/Berlin", 0.85, false, Set.of("press-and-hold")), Instant.now());

        assertThat(merged.displayName()).isEqualTo("Anna");
        assertThat(merged.level()).isEqualTo(CefrLevel.A2);
        assertThat(merged.learningReasons()).containsExactly(LearningReason.MOVING);
        assertThat(merged.dailyGoal()).isEqualTo(30);
        assertThat(merged.timezone()).isEqualTo("Europe/Berlin");
        assertThat(merged.playbackSpeed()).isEqualTo(0.85);
        assertThat(merged.genderColours()).isFalse();
        assertThat(merged.hintsSeen()).containsExactly("press-and-hold");
        assertThat(merged.guestImportedAt()).isNotNull();
    }

    @Test
    void whatTheLearnerChoseWinsOverTheGuest() {
        Learner chosen = fresh.with(new LearnerChange("Anna", CefrLevel.B1, Set.of(LearningReason.WORK), 40, "Asia/Amman", 0.75, false,
                Set.of("colours")));

        Learner merged = chosen.withGuestAnswers(new LearnerChange("Guest", CefrLevel.A1, Set.of(LearningReason.CULTURE), 20,
                "Europe/Berlin", 0.85, true, Set.of("press-and-hold")), Instant.now());

        assertThat(merged).usingRecursiveComparison().ignoringFields("hintsSeen", "guestImportedAt").isEqualTo(chosen);
        assertThat(merged.hintsSeen()).containsExactlyInAnyOrder("colours", "press-and-hold");
    }

    private static LearnerChange name(String name) {
        return new LearnerChange(name, null, null, null, null, null, null, null);
    }

    private static LearnerChange hints(String hint) {
        return new LearnerChange(null, null, null, null, null, null, null, Set.of(hint));
    }
}
