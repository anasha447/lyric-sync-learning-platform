package de.anashabib.lyricsync.statistics.application.usecase;

import de.anashabib.lyricsync.catalog.AllSongs;
import de.anashabib.lyricsync.catalog.AllSongs.LineText;
import de.anashabib.lyricsync.catalog.AllSongs.Title;
import de.anashabib.lyricsync.catalog.LibrarySearch;
import de.anashabib.lyricsync.statistics.application.port.in.StatisticsUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.dto.LineStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.Period;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SearchStatistics.Search;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SearchStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongOrder;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.WordStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.WordStatistics.MissingWord;
import de.anashabib.lyricsync.statistics.application.port.in.dto.WordStatistics.Word;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsReader;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsReader.Listens;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsReader.LookedUp;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class StatisticsService implements StatisticsUseCase {

    private static final int MOST = 20;
    private static final int SEARCHES_TO_CHECK = 200; // each one is searched again
    private static final Listens NONE = new Listens(0, 0, 0, 0);

    private final TotalsReader totals;
    private final AllSongs songs;
    private final LibrarySearch library;

    @Override
    public List<SongStatistics> songs(SongOrder order) {
        Map<UUID, Listens> listens = totals.listens(StatisticsDay.today(), StatisticsDay.startOf(Period.LAST_30_DAYS));
        Comparator<SongStatistics> byTitle = Comparator.comparing(SongStatistics::title, String.CASE_INSENSITIVE_ORDER);
        Comparator<SongStatistics> wanted = switch (order) {
            case TODAY -> Comparator.comparingLong(SongStatistics::today).reversed();
            case LAST_30_DAYS -> Comparator.comparingLong(SongStatistics::last30Days).reversed();
            case TOTAL -> Comparator.comparingLong(SongStatistics::total).reversed();
            case FULL_SHARE -> Comparator.comparingInt(SongStatistics::fullShare).reversed();
            case TITLE -> byTitle;
        };
        return songs.titles().stream()
                .filter(song -> song.published() || listens.containsKey(song.id()))
                .map(song -> of(song, listens.getOrDefault(song.id(), NONE)))
                .sorted(wanted.thenComparing(byTitle).thenComparing(SongStatistics::slug))
                .toList();
    }

    private static SongStatistics of(Title song, Listens listens) {
        int fullShare = listens.total() == 0 ? 0 : (int) Math.round(100.0 * listens.full() / listens.total());
        return new SongStatistics(song.id(), song.slug(), song.title(), song.published(),
                listens.today(), listens.month(), listens.total(), fullShare);
    }

    @Override
    public WordStatistics words(Period period) {
        var since = StatisticsDay.startOf(period);
        return new WordStatistics(
                totals.words(since, MOST).stream().map(word -> new Word(word.id(), word.word(), word.times())).toList(),
                stillMissing(totals.wordsWithoutMeaning(since)));
    }

    /** An admin may have linked a word since it was looked up, or have marked it as a name. Then nothing is left to do. */
    private List<MissingWord> stillMissing(List<LookedUp> lookedUp) {
        Map<UUID, Set<String>> missing = songs.wordsWithoutMeaning(lookedUp.stream().map(LookedUp::id).collect(toSet()));
        Map<UUID, String> titles = songs.titles().stream().collect(toMap(Title::id, Title::title));
        return lookedUp.stream()
                .filter(word -> missing.getOrDefault(word.id(), Set.of()).contains(word.word()))
                .collect(groupingBy(LookedUp::word)).entrySet().stream()
                .map(word -> new MissingWord(word.getKey(), word.getValue().stream().mapToLong(LookedUp::times).sum(),
                        word.getValue().stream().sorted(Comparator.comparingLong(LookedUp::times).reversed())
                                .map(place -> new WordStatistics.Song(place.id(), titles.get(place.id()))).toList()))
                .sorted(Comparator.comparingLong(MissingWord::times).reversed().thenComparing(MissingWord::word))
                .limit(MOST).toList();
    }

    /** The songs are counted now and not when somebody searched: a song that was added since then isn't missing any more. */
    @Override
    public SearchStatistics searches(Period period) {
        List<Search> mostFrequent = totals.searches(StatisticsDay.startOf(period), SEARCHES_TO_CHECK).stream()
                .map(searched -> new Search(searched.text(), searched.times(), library.songsFor(searched.text()))).toList();
        return new SearchStatistics(mostFrequent.stream().limit(MOST).toList(),
                mostFrequent.stream().filter(search -> search.songs() == 0).limit(MOST).toList());
    }

    @Override
    public Optional<List<LineStatistics>> lines(UUID songId, Period period) {
        return songs.linesOf(songId).map(lines -> totals.replays(songId, StatisticsDay.startOf(period)).entrySet().stream()
                .filter(line -> lines.containsKey(line.getKey())) // new lyrics can have replaced it
                .map(line -> {
                    LineText text = lines.get(line.getKey());
                    return new LineStatistics(line.getKey(), text.index(), text.text(), text.translation(), line.getValue());
                })
                .sorted(Comparator.comparingLong(LineStatistics::replays).reversed().thenComparing(LineStatistics::index))
                .limit(MOST).toList());
    }
}
