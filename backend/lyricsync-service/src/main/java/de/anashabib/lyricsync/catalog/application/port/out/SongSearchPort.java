package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.search.SongSearch;

import java.util.List;

/** Searches the published songs. Umlauts, accents and capitals don't matter. */
public interface SongSearchPort {

    /** Songs that have every word in their title or artist, the best match first. */
    SongPage<SongSummary> find(SongSearch search, int page, int size);

    /** Songs whose title or artist is written almost like the text, the most similar first. */
    List<SongSummary> similarTo(String text, int limit);
}
