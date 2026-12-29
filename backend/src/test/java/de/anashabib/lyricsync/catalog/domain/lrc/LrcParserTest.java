package de.anashabib.lyricsync.catalog.domain.lrc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class LrcParserTest {

    private final LrcParser parser = new LrcParser();

    @Test
    void parsesSingleTimestampedLine() {
        String lrc = "[00:15.26]Sie ist ein Model und sie sieht gut aus";
        ParsedLrc result = parser.parse(lrc, Duration.ofSeconds(218));
        assertThat(result.lines()).hasSize(1);
        assertThat(result.lines().getFirst().startMs()).isEqualTo(15_260);
        assertThat(result.lines().getFirst().text()).isEqualTo("Sie ist ein Model und sie sieht gut aus");
    }

    @ParameterizedTest
    @CsvSource({
            "'[00:15.2]Text',    15200",
            "'[00:15.26]Text',   15260",
            "'[00:15.263]Text',  15263",
            "'[01:42.55]Text',  102550",
            "'[00:15]Text',      15000"
    })
    void normalisesAllTimestampPrecisions(String input, int expectedMs) {
        assertThat(parser.parse(input, Duration.ofMinutes(5)).lines().getFirst().startMs())
                .isEqualTo(expectedMs);
    }

    @Test
    void capturesMetadataTags() {
        String lrc = "[ti:Das Model]\n[ar:Kraftwerk]\n[00:15.26]Sie ist ein Model";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));
        assertThat(result.metadata()).containsEntry("ti", "Das Model").containsEntry("ar", "Kraftwerk");
        assertThat(result.lines()).hasSize(1);
    }

    // LRC convention: a positive offset makes the lyrics appear sooner, a negative one later
    @Test
    void positiveOffsetShowsLyricsEarlier() {
        String lrc = "[offset:+250]\n[00:15.00]First line\n[00:20.00]Second line";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));
        assertThat(result.lines().get(0).startMs()).isEqualTo(14_750);
        assertThat(result.lines().get(1).startMs()).isEqualTo(19_750);
    }

    @Test
    void negativeOffsetShowsLyricsLater() {
        String lrc = "[offset:-500]\n[00:15.00]First line";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().startMs()).isEqualTo(15_500);
    }

    @Test
    void offsetClampsStartTimesAtZero() {
        String lrc = "[offset:+500]\n[00:00.30]Too early to go negative\n[00:01.00]Second line";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));
        assertThat(result.lines().get(0).startMs()).isEqualTo(0);
        assertThat(result.lines().get(1).startMs()).isEqualTo(500);
    }

    @Test
    void nonNumericOffsetIsLeftForTheValidator() {
        ParsedLrc result = parser.parse("[offset:abc]\n[00:15.00]Line", Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().startMs()).isEqualTo(15_000);
        assertThat(result.metadata()).containsEntry("offset", "abc");
    }

    @ParameterizedTest
    @CsvSource({"'+250', 250", "'-500', -500", "'0', 0", "' 120 ', 120"})
    void readsSignedWholeMillisecondsAsOffset(String raw, int expectedMs) {
        assertThat(LrcParser.offsetMs(raw)).hasValue(expectedMs);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "250ms", "+-5", "99999999999"})
    void rejectsAnythingElseAsOffset(String raw) {
        assertThat(LrcParser.offsetMs(raw)).isEmpty();
    }

    @Test
    void missingOrBlankOffsetMeansZero() {
        assertThat(LrcParser.offsetMs(null)).hasValue(0);
        assertThat(LrcParser.offsetMs(" ")).hasValue(0);
    }

    @Test
    void noOffsetTagLeavesTimestampsUnchanged() {
        ParsedLrc result = parser.parse("[00:15.00]No offset here", Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().startMs()).isEqualTo(15_000);
    }

    @Test
    void ignoresUtf8ByteOrderMark() {
        ParsedLrc result = parser.parse("﻿[00:15.26]Sie ist ein Model", Duration.ofMinutes(5));
        assertThat(result.lines()).hasSize(1);
        assertThat(result.lines().getFirst().startMs()).isEqualTo(15_260);
        assertThat(result.lines().getFirst().text()).isEqualTo("Sie ist ein Model");
    }

    @Test
    void keepsTextBeforeAMidLineTimestamp() {
        // only the timestamps at the start of a line are line times; one in the middle is a word timing
        ParsedLrc result = parser.parse("[00:10.00]Sie ist ein [00:12.00]Model", Duration.ofMinutes(5));
        assertThat(result.lines()).hasSize(1);
        assertThat(result.lines().getFirst().startMs()).isEqualTo(10_000);
        assertThat(result.lines().getFirst().text()).isEqualTo("Sie ist ein Model");
    }

    @Test
    void stripsEnhancedLrcWordTags() {
        String lrc = "[00:12.00]<00:12.00>Sie <00:12.40>ist <00:12.80>ein Model<00:14.00>";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().startMs()).isEqualTo(12_000);
        assertThat(result.lines().getFirst().text()).isEqualTo("Sie ist ein Model");
    }

    @Test
    void lineWithOnlyWordTagsIsInstrumental() {
        ParsedLrc result = parser.parse("[01:20.00]<01:20.00> <01:21.00>", Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().instrumental()).isTrue();
    }

    @Test
    void expandsRepeatedTimestampsIntoSeparateLines() {
        String lrc = "[00:24.10][01:42.55]Sie wirkt so kühl, an sie kommt niemand ran";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));

        assertThat(result.lines()).hasSize(2);
        assertThat(result.lines()).extracting(LrcLine::startMs)
                .containsExactly(24_100, 102_550);
    }

    @Test
    void sortsLinesByStartTimeRegardlessOfInputOrder() {
        String lrc = "[00:20.00]Second chronologically\n[00:10.00]First chronologically";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));

        assertThat(result.lines()).extracting(LrcLine::startMs)
                .containsExactly(10_000, 20_000);
    }

    @Test
    void flagsTimestampWithNoTextAsInstrumental() {
        ParsedLrc result = parser.parse("[01:20.00]", Duration.ofMinutes(5));
        assertThat(result.lines().getFirst().instrumental()).isTrue();
    }
    @Test
    void derivesEndMsFromNextLinesStart() {
        String lrc = "[00:10.00]First\n[00:20.00]Second";
        ParsedLrc result = parser.parse(lrc, Duration.ofMinutes(5));

        // The first line should end exactly when the second line begins (20,000 ms)
        assertThat(result.lines().get(0).endMs()).isEqualTo(20_000);
    }

    @Test
    void derivesLastLinesEndMsFromTrackDuration() {
        ParsedLrc result = parser.parse("[00:10.00]Only line", Duration.ofSeconds(200));

        // The last line should end when the track ends (200,000 ms)
        assertThat(result.lines().getFirst().endMs()).isEqualTo(200_000);
    }

    @Test
    void readsATagOnlyAtTheStartOfALine() {
        ParsedLrc result = parser.parse("  [ti: Das Model ]\nnot a tag [ar:Kraftwerk]\n[00:15.00]Line", Duration.ofMinutes(5));
        assertThat(result.metadata()).containsOnlyKeys("ti").containsEntry("ti", "Das Model");
    }

    @ParameterizedTest
    @ValueSource(strings = {"[ti]", "[ti:]", "[ti:no end", "[:value]", "[t1:value]", "["})
    void ignoresABrokenTag(String line) {
        ParsedLrc result = parser.parse(line + "\n[00:15.00]Line", Duration.ofMinutes(5));
        assertThat(result.metadata()).isEmpty();
        assertThat(result.lines()).hasSize(1);
    }

    // Reading a line must take time in step with its length. Where it grows with the square of the length,
    // these 200,000 characters take far longer than the limit; read once from start to end, a few milliseconds.
    @ParameterizedTest
    @ValueSource(strings = {"[A:", "[A:\\", "[a", "[", " ", " [", "<", "[00:01", "[00:01.00] ", "x <00:01.00> "})
    void staysFastOnALongUnusualLine(String repeated) {
        String line = repeated.repeat(200_000 / repeated.length());
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> parser.parse(line, Duration.ofMinutes(5)));
    }
}
