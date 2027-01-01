package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.SongScores;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The numbers behind "most listened" and "most favourited". */
@Component
@RequiredArgsConstructor
class SongRanking {

    /** With less, the order would be chance: this many songs need this many listens or favourites each. */
    private static final int ENOUGH_SONGS = 3;
    private static final int ENOUGH_FOR_A_SONG = 3;

    private final List<SongScores> counters;
    private final PublishedSongs published;

    /** Empty for an order that needs no numbers. */
    Map<UUID, Long> scoresFor(SongOrder order) {
        return counterOf(order).map(SongScores::scores).orElse(Map.of());
    }

    /** The orders worth offering now. */
    List<SongOrder> available() {
        return Arrays.stream(SongOrder.values())
                .filter(order -> counterOf(order).map(counter -> enough(counter.scores())).orElse(true))
                .toList();
    }

    private boolean enough(Map<UUID, Long> scores) {
        List<UUID> known = scores.entrySet().stream().filter(song -> song.getValue() >= ENOUGH_FOR_A_SONG).map(Map.Entry::getKey).toList();
        return known.size() >= ENOUGH_SONGS && published.among(known).size() >= ENOUGH_SONGS;
    }

    private Optional<SongScores> counterOf(SongOrder order) {
        return counters.stream().filter(counter -> counter.order() == order).findFirst();
    }
}
