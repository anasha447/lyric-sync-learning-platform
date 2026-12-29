package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedToken;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort.Entry;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort.StoredToken;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static java.util.stream.Collectors.toSet;

/**
 * Published songs change rarely and are read by every learner, so they're kept in memory.
 * {@link PublishedSongCacheEvictor} empties the caches whenever a song is published, unpublished
 * or re-analysed; the time limit in application.yaml is only a safety net.
 */
@Component
@RequiredArgsConstructor
public class BrowseSongsService implements BrowseSongsUseCase {

    private static final Entry UNMATCHED = new Entry(null, List.of());

    private final PublishedSongQueryPort query;
    private final TokenRepositoryPort tokens;
    private final DictionaryPort dictionary;

    // empty pages aren't cached: pages that don't exist would otherwise push out the real ones
    @Override
    @Cacheable(cacheNames = CatalogCaches.PUBLISHED_SONG_PAGES, key = "#level + ':' + #page", unless = "#result.items().isEmpty()")
    public SongPage<SongSummary> listPublished(CefrLevel level, int page) {
        return query.findPublished(level, page, PAGE_SIZE);
    }

    // "not found" isn't cached: random slugs would otherwise fill the cache
    @Override
    @Cacheable(cacheNames = CatalogCaches.PUBLISHED_SONGS, key = "#slug.value()", unless = "#result == null")
    public Optional<PublishedSong> findPublished(Slug slug) {
        return query.findPublishedBySlug(slug).map(song -> song.withTokens(tokensOf(song.song().id())));
    }

    private Map<Integer, List<PublishedToken>> tokensOf(UUID songId) {
        Map<Integer, List<StoredToken>> stored = tokens.findBySong(songId);
        Set<UUID> entryIds = stored.values().stream().flatMap(List::stream)
                .map(word -> word.token().dictionaryEntryId())
                .filter(Objects::nonNull)
                .collect(toSet());
        Map<UUID, Entry> entries = dictionary.entries(entryIds); // once for the whole song, not once per word

        Map<Integer, List<PublishedToken>> published = new HashMap<>();
        stored.forEach((line, words) -> published.put(line, words.stream()
                .map(word -> published(word, entries))
                .toList()));
        return published;
    }

    private static PublishedToken published(StoredToken word, Map<UUID, Entry> entries) {
        UUID entryId = word.token().dictionaryEntryId();
        Entry entry = entryId == null ? UNMATCHED : entries.getOrDefault(entryId, UNMATCHED);
        return new PublishedToken(word.id(), word.partnerId(), word.token(), entry.partOfSpeech(), entry.meanings());
    }
}
