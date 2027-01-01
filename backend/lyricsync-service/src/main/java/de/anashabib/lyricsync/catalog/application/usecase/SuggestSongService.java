package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.SongSuggestions;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class SuggestSongService implements SongSuggestions {

    private final PublishedSongQueryPort library;
    private final PublishedSongs songs;
    private final SongRanking ranking;

    @Override
    public Optional<PublishedSongs.Card> next(String level, Set<UUID> without) {
        SongOrder order = ranking.available().contains(SongOrder.MOST_LISTENED) ? SongOrder.MOST_LISTENED : SongOrder.LATEST;
        LibraryFilter filter = new LibraryFilter(level == null ? null : CefrLevel.valueOf(level), null, order);
        return library.findFirst(filter, ranking.scoresFor(order), without).map(id -> songs.cardsOf(List.of(id)).get(id));
    }
}
