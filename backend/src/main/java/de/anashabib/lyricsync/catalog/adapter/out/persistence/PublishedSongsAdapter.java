package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.SongJpaRepository;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A plain read without any rules, so there is no use case in between. */
@Repository
class PublishedSongsAdapter implements PublishedSongs {

    private final SongJpaRepository songs;
    private final String mediaBaseUrl;

    PublishedSongsAdapter(SongJpaRepository songs, @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.songs = songs;
        this.mediaBaseUrl = mediaBaseUrl;
    }

    @Override
    public Map<UUID, Card> cardsOf(Collection<UUID> songIds) {
        return songs.findCardsAmong(songIds, SongStatus.PUBLISHED).stream()
                .map(song -> new Card(song.id(), song.slug(), song.title(), song.artistName(), song.level() == null ? null : song.level().name(),
                        song.durationMs(), song.coverKey() == null ? null : mediaBaseUrl + "/" + song.coverKey()))
                .collect(Collectors.toMap(Card::id, Function.identity()));
    }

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
