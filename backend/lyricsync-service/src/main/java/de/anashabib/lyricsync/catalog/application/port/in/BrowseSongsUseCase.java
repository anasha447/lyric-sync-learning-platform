package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.Optional;

/** What learners (and guests) can read: published songs only. */
public interface BrowseSongsUseCase {
    int PAGE_SIZE = 20;

    /** @param level null for every level */
    SongPage<SongSummary> listPublished(CefrLevel level, int page);

    Optional<PublishedSong> findPublished(Slug slug);
}
