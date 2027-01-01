package de.anashabib.lyricsync.statistics.application.port.in;

import de.anashabib.lyricsync.statistics.application.port.in.dto.LineStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.Period;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SearchStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongOrder;
import de.anashabib.lyricsync.statistics.application.port.in.dto.SongStatistics;
import de.anashabib.lyricsync.statistics.application.port.in.dto.WordStatistics;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The numbers for the admin: which songs work, and which words and lines are hard. */
public interface StatisticsUseCase {

    /** Every song of the library, also without a listen, and offline songs that have some. */
    List<SongStatistics> songs(SongOrder order);

    /** At most 20 of each kind. */
    WordStatistics words(Period period);

    /** At most 20 of each kind. */
    SearchStatistics searches(Period period);

    /** At most 20 lines, the most replayed first; empty if there is no such song. */
    Optional<List<LineStatistics>> lines(UUID songId, Period period);
}
