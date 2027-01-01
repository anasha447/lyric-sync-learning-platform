package de.anashabib.lyricsync.statistics.application.usecase;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.SongScores;
import de.anashabib.lyricsync.statistics.application.port.in.dto.Period;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lets the library sort by listens without knowing who counts them. */
@Service
@RequiredArgsConstructor
class ListenScores implements SongScores {

    private final TotalsReader totals;

    @Override
    public SongOrder order() {
        return SongOrder.MOST_LISTENED;
    }

    @Override
    public Map<UUID, Long> scores() {
        return totals.listens(StatisticsDay.today(), StatisticsDay.startOf(Period.LAST_30_DAYS)).entrySet().stream()
                .filter(song -> song.getValue().month() > 0)
                .collect(Collectors.toMap(Map.Entry::getKey, song -> song.getValue().month()));
    }
}
