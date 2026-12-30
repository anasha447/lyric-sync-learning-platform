package de.anashabib.lyricsync.learning.domain.model;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A word at one place in a song. */
public record HeardWord(UUID entryId, UUID lineId) {

    /**
     * The words a song repeats most, each with the first line it stands in. Equal ones keep the order of the song.
     *
     * @param song    every word of the song, in order
     * @param without entries the learner already has
     */
    public static List<HeardWord> mostRepeated(List<HeardWord> song, Set<UUID> without, int count) {
        Map<UUID, List<HeardWord>> places = song.stream()
                .filter(word -> !without.contains(word.entryId()))
                .collect(Collectors.groupingBy(HeardWord::entryId, LinkedHashMap::new, Collectors.toList()));
        return places.values().stream()
                .sorted(Comparator.comparing((List<HeardWord> word) -> word.size()).reversed())
                .limit(Math.max(count, 0))
                .map(List::getFirst)
                .toList();
    }
}
