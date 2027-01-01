package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.LibrarySearch;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.SearchSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSearchResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.SongSearchPort;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.search.SongSearch;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Not kept in our memory: people type endless different texts, which would push out the library's pages. */
@Component
@RequiredArgsConstructor
public class SearchSongsService implements SearchSongsUseCase, LibrarySearch {

    private static final int MAX_SIMILAR = 6;

    private final SongSearchPort songs;

    @Override
    public SongSearchResult search(String text, CefrLevel level, int page) {
        SongSearch search = SongSearch.of(text, level);
        if (search.isEmpty()) {
            return new SongSearchResult(new SongPage<>(List.of(), page, BrowseSongsUseCase.PAGE_SIZE, 0), List.of());
        }
        SongPage<SongSummary> found = songs.find(search, page, BrowseSongsUseCase.PAGE_SIZE);
        // without the level: the song may exist, only easier or harder than the person thought
        boolean mistyped = found.totalItems() == 0 && !search.words().isEmpty();
        return new SongSearchResult(found, mistyped ? songs.similarTo(search.text(), MAX_SIMILAR) : List.of());
    }

    @Override
    public int songsFor(String text) {
        SongSearch search = SongSearch.of(text, null);
        return search.isEmpty() ? 0 : Math.toIntExact(songs.find(search, 0, 1).totalItems());
    }
}
