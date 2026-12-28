package de.anashabib.lyricsync.dictionary.application.port.out;

import de.anashabib.lyricsync.dictionary.domain.model.Candidate;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface DictionaryLookupPort {

    /** All entries each spelling leads to, ignoring case. A spelling without any is missing from the map. */
    Map<String, List<Candidate>> findByForms(Collection<String> spellings);
}
