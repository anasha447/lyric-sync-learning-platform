package de.anashabib.lyricsync.dictionary.adapter.out.wiktionary;

import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WiktionaryFileSourceTest {

    private static final String HUND = """
            {"word":"Hund","pos":"noun","lang_code":"de","head_templates":[{"expansion":"Hund m (strong)"}],"senses":[{"glosses":["dog"]}]}
            """.strip();
    private static final String ENGLISH = """
            {"word":"hand","pos":"noun","lang_code":"en","senses":[{"glosses":["part of the arm"]}]}
            """.strip();

    private final WiktionaryFileSource source = new WiktionaryFileSource(JsonMapper.shared());

    @TempDir
    Path dir;

    @Test
    void readsPlainAndCompressedFiles() throws IOException {
        assertThat(read(Files.writeString(dir.resolve("plain.jsonl"), HUND + "\n"))).hasSize(1);
        assertThat(read(Files.write(dir.resolve("packed.jsonl.gz"), gzip(HUND + "\n")))).hasSize(1);
    }

    @Test
    void keepsOnlyGermanWords() throws IOException {
        // so the extract of the whole Wiktionary works too, not just the German one
        assertThat(read(Files.writeString(dir.resolve("all.jsonl"), ENGLISH + "\n" + HUND + "\n\n"))).hasSize(1);
    }

    @Test
    void namesTheLineThatIsNotJson() throws IOException {
        Path broken = Files.writeString(dir.resolve("broken.jsonl"), HUND + "\n{\"word\":\n");
        assertThatThrownBy(() -> read(broken)).hasMessageContaining("line 2");
    }

    @Test
    void failsOnADownloadThatStoppedHalfway() throws IOException {
        byte[] whole = gzip((HUND + "\n").repeat(500));
        Path half = Files.write(dir.resolve("half.jsonl.gz"), Arrays.copyOf(whole, whole.length / 2));
        assertThatThrownBy(() -> read(half)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void failsOnAMissingFile() {
        assertThatThrownBy(() -> read(dir.resolve("nope.jsonl"))).hasMessageContaining("nope.jsonl");
    }

    private List<SourceWord> read(Path file) {
        try (Stream<SourceWord> words = source.read(file)) {
            return words.toList();
        }
    }

    private static byte[] gzip(String text) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(bytes)) {
            gzip.write(text.getBytes(StandardCharsets.UTF_8));
        }
        return bytes.toByteArray();
    }
}
