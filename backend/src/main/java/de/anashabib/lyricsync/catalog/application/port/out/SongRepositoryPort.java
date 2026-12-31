package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.CoverKey;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SongRepositoryPort {
    Song save(Song song);
    Optional<Song> findById(UUID id);
    /** The songs that still wait for an analysis which started before this moment. */
    List<UUID> findAnalysisStartedBefore(Instant limit);
    boolean existsBySlug(Slug slug);
    boolean isCoverUsed(CoverKey key);
}
