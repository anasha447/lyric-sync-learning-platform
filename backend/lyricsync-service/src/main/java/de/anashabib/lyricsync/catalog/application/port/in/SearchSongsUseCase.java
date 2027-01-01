package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSearchResult;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

/** Finds published songs by title, artist and level. */
public interface SearchSongsUseCase {

    /** @param level null for every level; a level inside the text wins over it */
    SongSearchResult search(String text, CefrLevel level, int page);
}
