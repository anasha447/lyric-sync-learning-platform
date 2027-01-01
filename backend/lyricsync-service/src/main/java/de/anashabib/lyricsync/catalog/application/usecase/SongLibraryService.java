package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongLibrary;
import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Not kept in our memory: everybody leaves out other songs. */
@Component
@RequiredArgsConstructor
class SongLibraryService implements SongLibrary {

    private final PublishedSongQueryPort query;
    private final PublishedSongs published;
    private final SongRanking ranking;

    @Override
    @Transactional(readOnly = true)
    public Page without(Collection<UUID> songIds, String level, String category, String order, int page) {
        if (page < 0 || page > BrowseSongsUseCase.MAX_PAGE) {
            throw new IllegalArgumentException("page must be between 0 and " + BrowseSongsUseCase.MAX_PAGE);
        }
        LibraryFilter filter = new LibraryFilter(level == null ? null : CefrLevel.fromCode(level),
                category == null ? null : new Slug(category), SongOrder.fromCode(order), Set.copyOf(songIds));
        SongPage<SongSummary> songs = query.findPublished(filter, ranking.scoresFor(filter.order()), page, BrowseSongsUseCase.PAGE_SIZE);
        List<UUID> inOrder = songs.items().stream().map(SongSummary::id).toList();
        Map<UUID, PublishedSongs.Card> cards = published.cardsOf(inOrder);
        return new Page(inOrder.stream().map(cards::get).filter(Objects::nonNull).toList(),
                songs.page(), songs.size(), songs.totalItems(), songs.totalPages());
    }
}
