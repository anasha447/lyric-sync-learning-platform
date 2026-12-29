package de.anashabib.lyricsync.dictionary.application.port.in;

import de.anashabib.lyricsync.dictionary.application.port.in.dto.ImportSummary;
import java.nio.file.Path;

public interface ImportDictionaryUseCase {

    /**
     * Replaces the imported part of the dictionary with the words in this file. All or nothing: if it
     * fails, the old dictionary stays. Entries keep their ids, and entries written by hand are untouched.
     */
    ImportSummary importFrom(Path file);
}
