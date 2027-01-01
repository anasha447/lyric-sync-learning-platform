package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedToken;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.CategoryRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort.Entry;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort.StoredToken;
import de.anashabib.lyricsync.catalog.domain.FittingMeanings;
import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;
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
 * {@link LibraryCopies} clears them whenever the library changes.
 */
@Component
@RequiredArgsConstructor
public class BrowseSongsService implements BrowseSongsUseCase {

    private static final Entry UNMATCHED = new Entry(null, List.of(), KeyForms.NONE);

    private final PublishedSongQueryPort query;
    private final TokenRepositoryPort tokens;
    private final CaseRepositoryPort cases;
    private final DictionaryPort dictionary;
    private final CategoryRepositoryPort categories;
    private final SongRanking ranking;

    // empty pages aren't cached: pages that don't exist would otherwise push out the real ones
    @Override
    @Cacheable(cacheNames = LibraryCopies.PAGES, key = "{#filter, #page}", unless = "#result.items().isEmpty()")
    public SongPage<SongSummary> listPublished(LibraryFilter filter, int page) {
        return query.findPublished(filter, ranking.scoresFor(filter.order()), page, PAGE_SIZE);
    }

    @Override
    @Cacheable(cacheNames = LibraryCopies.PAGES, key = "'orders'")
    public List<SongOrder> orders() {
        return ranking.available();
    }

    // "not found" isn't cached: random slugs would otherwise fill the cache
    @Override
    @Cacheable(cacheNames = LibraryCopies.SONGS, key = "#slug.value()", unless = "#result == null")
    public Optional<PublishedSong> findPublished(Slug slug) {
        return query.findPublishedBySlug(slug).map(song -> song.with(tokensOf(song.song()), casesOf(song.song().id()),
                categories.findBySong(song.song().id())));
    }

    private Map<Integer, List<PublishedToken>> tokensOf(Song song) {
        Map<Integer, List<StoredToken>> stored = tokens.findBySong(song.id());
        Set<UUID> entryIds = stored.values().stream().flatMap(List::stream)
                .map(word -> word.token().dictionaryEntryId())
                .filter(Objects::nonNull)
                .collect(toSet());
        Map<UUID, Entry> entries = dictionary.entries(entryIds); // once for the whole song, not once per word

        Map<Integer, List<PublishedToken>> published = new HashMap<>();
        stored.forEach((line, words) -> published.put(line, words.stream()
                .map(word -> published(word, entries, song.lines().get(line).contextualTranslation()))
                .toList()));
        return published;
    }

    private Map<Integer, List<PublishedCase>> casesOf(UUID songId) {
        Map<Integer, List<PublishedCase>> confirmed = new HashMap<>();
        cases.findBySong(songId).forEach((line, groups) -> confirmed.put(line, groups.stream()
                .filter(group -> group.confirmed() != null)
                .map(group -> new PublishedCase(group.group().charStart(), group.group().charEnd(), group.confirmed(), group.explanation()))
                .toList()));
        return confirmed;
    }

    private static PublishedToken published(StoredToken word, Map<UUID, Entry> entries, String translation) {
        UUID entryId = word.token().dictionaryEntryId();
        Entry entry = entryId == null ? UNMATCHED : entries.getOrDefault(entryId, UNMATCHED);
        return new PublishedToken(word.id(), word.partnerId(), word.token(), entry.partOfSpeech(),
                FittingMeanings.shorten(word.meaningsOutOf(entry.meanings(), translation)), entry.forms());
    }
}
