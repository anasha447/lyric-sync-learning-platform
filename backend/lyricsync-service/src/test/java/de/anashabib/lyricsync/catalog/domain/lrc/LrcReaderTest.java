package de.anashabib.lyricsync.catalog.domain.lrc;

import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class LrcReaderTest {

    private static final Duration TRACK = Duration.ofMinutes(3);

    private final LrcReader reader = new LrcReader();

    @Test
    void readsAFileAndPastedTextTheSameWay() {
        String lrc = "[ti:Lied]\n[00:10.00]Über den Wolken\n[00:20.00]";

        LrcReader.Result fromFile = reader.read(lrc.getBytes(StandardCharsets.UTF_8), TRACK);

        assertThat(fromFile.errors()).isEmpty();
        assertThat(fromFile.lines()).containsExactly(
                new LrcLine(10_000, 20_000, "Über den Wolken", false),
                new LrcLine(20_000, 180_000, "", true));
        assertThat(reader.read(lrc, TRACK)).isEqualTo(fromFile);
    }

    @Test
    void readsAFileFromAnOldWindowsProgram() {
        byte[] file = "[00:10.00]Über den Wolken".getBytes(Charset.forName("windows-1252"));

        assertThat(reader.read(file, TRACK).lines()).extracting(LrcLine::text).containsExactly("Über den Wolken");
    }

    @Test
    void listsEveryMistakeAndGivesNoLines() {
        LrcReader.Result result = reader.read("[offset:abc]\n[10:00.00]After the end", TRACK);

        assertThat(result.lines()).isEmpty();
        assertThat(result.errors()).extracting(ValidationError::message)
                .anyMatch(m -> m.contains("[offset:abc]"))
                .anyMatch(m -> m.contains("exceeds track duration"));
    }

    @Test
    void reportsAFileThatIsNotText() {
        byte[] file = {(byte) 0x81, (byte) 0x8D}; // valid neither in UTF-8 nor in Windows-1252

        assertThat(reader.read(file, TRACK).errors()).singleElement()
                .extracting(ValidationError::message).asString().startsWith("Could not read .lrc file");
    }

    @Test
    void refusesMoreThan200Kilobytes() {
        String line = "[00:10.00]" + "x".repeat(89) + "\n"; // 100 bytes
        String tooBig = line.repeat(2049);                   // 204,900 bytes, the limit is 204,800

        assertThat(reader.read(tooBig.getBytes(StandardCharsets.UTF_8), TRACK).errors())
                .containsExactly(ValidationError.fileLevel("The lyrics are too big: at most 200 KB are allowed"));
        assertThat(reader.read(tooBig, TRACK).errors())
                .containsExactly(ValidationError.fileLevel("The lyrics are too big: at most 200 KB are allowed"));
        assertThat(reader.read(line.repeat(2048), TRACK).errors())
                .extracting(ValidationError::message).noneMatch(m -> m.contains("too big"));
    }

    @Test
    void countsBytesNotCharactersForPastedText() {
        String umlauts = ("ü".repeat(499) + "\n").repeat(210); // 105,000 characters, but 209,790 bytes

        assertThat(reader.read(umlauts, TRACK).errors()).singleElement()
                .extracting(ValidationError::message).asString().contains("too big");
    }

    @Test
    void refusesALineOver500CharactersAndSaysWhichOne() {
        String start = "[00:10.00]";
        String longest = start + "x".repeat(490);

        assertThat(reader.read(longest, TRACK).errors()).isEmpty();
        assertThat(reader.read("[ti:Lied]\r\n\r\n" + longest + "x", TRACK).errors()).containsExactly(
                ValidationError.fileLevel("Line 3 of the lyrics has 501 characters; at most 500 are allowed"));
    }
}
