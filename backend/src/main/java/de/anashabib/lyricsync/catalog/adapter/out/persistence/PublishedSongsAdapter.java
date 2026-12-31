package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.SongJpaRepository;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class PublishedSongsAdapter implements PublishedSongs {

    private final SongJpaRepository songs;

    @Override
    public Set<UUID> among(Collection<UUID> songIds) {
        return songs.findIdsAmong(songIds, SongStatus.PUBLISHED);
    }

    @Override
    public Map<UUID, String> levelsOf(Collection<UUID> songIds) {
        return songs.findLevelsAmong(songIds, SongStatus.PUBLISHED).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((CefrLevel) row[1]).name()));
    }

    @Override
    public Map<String, Integer> countPerLevel() {
        return songs.countPerLevel(SongStatus.PUBLISHED).stream()
                .collect(Collectors.toMap(row -> ((CefrLevel) row[0]).name(), row -> Math.toIntExact((Long) row[1])));
    }
}
