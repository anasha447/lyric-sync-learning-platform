package de.anashabib.lyricsync.statistics.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.statistics.application.port.in.CountListenUseCase;
import de.anashabib.lyricsync.statistics.application.port.in.dto.ListenReport;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsStore;
import de.anashabib.lyricsync.statistics.application.port.out.TotalsStore.Word;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class CountListenService implements CountListenUseCase {

    /** One calendar for everybody. A learner's own time zone would say something about them. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private final PublishedSongs songs;
    private final PublishedLines lines;
    private final TotalsStore totals;

    @Override
    @Transactional
    public boolean count(ListenReport report) {
        UUID song = report.songId();
        if (songs.among(Set.of(song)).isEmpty()) {
            return false;
        }
        LocalDate today = LocalDate.now(ZONE);
        if (report.listened()) {
            totals.addListen(today, song, report.finished());
        }
        if (!report.lookups().isEmpty()) {
            Map<Word, Integer> lookups = new HashMap<>(); // the same word can stand in several lines
            lines.wordsIn(song, report.lookups().keySet()).forEach((token, word) ->
                    lookups.merge(new Word(word.entryId(), word.text()), report.lookups().get(token), Integer::sum));
            totals.addLookups(today, song, lookups);
        }
        if (!report.replays().isEmpty()) {
            Map<UUID, Integer> replays = new HashMap<>(report.replays());
            replays.keySet().retainAll(lines.linesIn(song, report.replays().keySet()));
            totals.addReplays(today, song, replays);
        }
        return true;
    }
}
