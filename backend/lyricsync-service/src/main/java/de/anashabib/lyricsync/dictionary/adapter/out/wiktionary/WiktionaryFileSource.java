package de.anashabib.lyricsync.dictionary.adapter.out.wiktionary;

import de.anashabib.lyricsync.dictionary.application.port.out.DictionarySourcePort;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * Reads a Wiktionary extract by kaikki.org: one JSON record per line, plain or gzipped. Records in
 * other languages are skipped, so both the German file and the one with every language work.
 */
@Component
@RequiredArgsConstructor
class WiktionaryFileSource implements DictionarySourcePort {

    private static final int BUFFER = 1 << 16;

    private final JsonMapper json;

    @Override
    public Stream<SourceWord> read(Path file) {
        BufferedReader reader = open(file);
        AtomicLong lineNumber = new AtomicLong();
        return reader.lines()
                .onClose(() -> close(reader))
                .peek(line -> lineNumber.incrementAndGet())
                .filter(line -> !line.isBlank())
                .map(line -> parse(line, file, lineNumber.get()))
                .filter(record -> record.path("lang_code").asString("").equals("de"))
                .flatMap(record -> WiktionaryRecordMapper.map(record).stream());
    }

    private JsonNode parse(String line, Path file, long lineNumber) {
        try {
            return json.readTree(line);
        } catch (JacksonException e) {
            throw new IllegalArgumentException(file.getFileName() + ", line " + lineNumber + " is not valid JSON", e);
        }
    }

    private static BufferedReader open(Path file) {
        try {
            InputStream bytes = Files.newInputStream(file);
            if (file.toString().endsWith(".gz")) {
                bytes = new GZIPInputStream(bytes, BUFFER);
            }
            return new BufferedReader(new InputStreamReader(bytes, StandardCharsets.UTF_8), BUFFER);
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read " + file, e);
        }
    }

    private static void close(BufferedReader reader) {
        try {
            reader.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
