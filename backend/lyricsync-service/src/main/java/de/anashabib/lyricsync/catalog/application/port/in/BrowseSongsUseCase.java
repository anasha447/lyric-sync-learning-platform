package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Slug;

import java.util.List;
import java.util.Optional;

/** What learners (and guests) can read: published songs only. */
public interface BrowseSongsUseCase {
    int PAGE_SIZE = 20;
    int MAX_PAGE = 1000; // 20,000 songs; the database reads and drops every song before a page

    /** The library, sorted and filtered. */
    SongPage<SongSummary> listPublished(LibraryFilter filter, int page);

    /** The orders that make sense now. "Most listened" is missing while hardly anybody listened. */
    List<SongOrder> orders();

    Optional<PublishedSong> findPublished(Slug slug);
}
