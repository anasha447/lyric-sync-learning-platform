package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;

public interface DictionaryPort {

    /** The same tokens, each linked to its dictionary entry where there is one. */
    SongAnalysis link(SongAnalysis analysis);
}
