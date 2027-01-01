package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Slug;

import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

/**
 * Reads for the public side. Separate from SongRepositoryPort, which loads and saves whole songs:
 * the library list needs a join with the artist and no lines at all.
 */
public interface PublishedSongQueryPort {
    /** @param scores the numbers to sort by, the highest first; empty for an order that needs none */
    SongPage<SongSummary> findPublished(LibraryFilter filter, Map<UUID, Long> scores, int page, int size);

    /** The first song of that list that isn't one of these. */
    Optional<UUID> findFirst(LibraryFilter filter, Map<UUID, Long> scores, Set<UUID> without);

    Optional<PublishedSong> findPublishedBySlug(Slug slug);
}
