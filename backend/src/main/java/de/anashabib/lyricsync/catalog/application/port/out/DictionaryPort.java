package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface DictionaryPort {

    /** The same tokens, each linked to its dictionary entry where there is one. */
    SongAnalysis link(SongAnalysis analysis);

    /** What these entries say. An id without an entry is missing from the map. */
    Map<UUID, Entry> entries(Set<UUID> entryIds);

    /** All entries this spelling can belong to. */
    List<EntryChoice> search(String spelling);

    /** The entry, with the gender this spelling has. */
    Optional<EntryChoice> entry(UUID id, String spelling);

    record Entry(String partOfSpeech, List<String> meanings, KeyForms forms) {
    }
}
