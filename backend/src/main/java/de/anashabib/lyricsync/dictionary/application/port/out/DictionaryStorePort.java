package de.anashabib.lyricsync.dictionary.application.port.out;

import de.anashabib.lyricsync.dictionary.application.port.in.dto.ImportSummary;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;

import java.util.stream.Stream;

public interface DictionaryStorePort {

    /** Replaces the imported entries and forms in one transaction, and reports what is stored afterwards. */
    ImportSummary replaceImported(Stream<SourceWord> words);
}
