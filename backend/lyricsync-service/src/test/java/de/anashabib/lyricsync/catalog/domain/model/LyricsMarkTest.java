package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LyricsMarkTest {

    private static final String LINE = "Ich singt im Regen, singt";

    @Test
    void findsWholeWordsOnly() {
        assertThat(mark(LINE, "sing", "sang")).isNull();
        assertThat(mark(LINE, "rennt", "rennen")).isNull();
        assertThat(mark(LINE, "", "x")).isNull();
        assertThat(mark("Regen im Gesicht", "im", "in").start()).isEqualTo(6);
        assertThat(mark(LINE, "Regen,", "Segen.")).satisfies(mark -> {
            assertThat(mark.wrong()).isEqualTo("Regen");
            assertThat(mark.suggestions()).containsExactly("Segen");
        });
    }

    @Test
    void aSuggestionThatChangesNothingIsNoMark() {
        assertThat(mark(LINE, "singt", "singt", " singt,")).isNull();
        assertThat(mark(LINE, "singt")).as("no idea what it is, but listen").isNotNull();
    }

    @Test
    void isOnlyAboutTheWordsThatChange() {
        LyricsMark mark = mark("Ich schlafe allein durch die Stadt", "Ich schlafe allein durch die Stadt",
                "Ich laufe allein durch die Stadt", "Ich schlendere allein durch die Stadt");

        assertThat(mark.wrong()).isEqualTo("schlafe");
        assertThat(mark.start()).isEqualTo(4);
        assertThat(mark.suggestions()).containsExactly("laufe", "schlendere");
        assertThat(mark("so so gut", "so so", "so").wrong()).as("a word less").isEqualTo("so so");
    }

    @Test
    void correctsSeveralPlacesInOneLine() {
        assertThat(LyricsMark.correct(LINE, List.of(accepted(0, "Ich", "Er", false), accepted(13, "Regen", "Schneegestöber", false))))
                .isEqualTo("Er singt im Schneegestöber, singt");
        assertThat(LyricsMark.correct(LINE, List.of(accepted(0, "Ich", "Er", false), accepted(4, "singt", "Ganz anders", true))))
                .isEqualTo("Ganz anders");
        assertThat(LyricsMark.correct(LINE, List.of())).isEqualTo(LINE);
    }

    private static LyricsMark mark(String line, String wrong, String... suggestions) {
        return LyricsMark.found(line, wrong, List.of(suggestions), "why").orElse(null);
    }

    private static LyricsMark accepted(int start, String wrong, String correction, boolean wholeLine) {
        return new LyricsMark(UUID.randomUUID(), LINE, start, wrong, List.of(), "why", MarkDecision.ACCEPTED, correction, wholeLine);
    }
}
