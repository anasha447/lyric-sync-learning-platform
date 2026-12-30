package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.SongJpaRepository;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class PublishedSongsAdapter implements PublishedSongs {

    private final SongJpaRepository songs;

    @Override
    public Set<UUID> among(Collection<UUID> songIds) {
        return songs.findIdsAmong(songIds, SongStatus.PUBLISHED);
    }
}
