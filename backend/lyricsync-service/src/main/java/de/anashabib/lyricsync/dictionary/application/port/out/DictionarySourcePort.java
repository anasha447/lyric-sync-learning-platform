package de.anashabib.lyricsync.dictionary.application.port.out;

import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;

import java.nio.file.Path;
import java.util.stream.Stream;

public interface DictionarySourcePort {

    /** Reads the file word by word, never as a whole: it can be larger than memory. Close the stream. */
    Stream<SourceWord> read(Path file);
}
