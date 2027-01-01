package de.anashabib.lyricsync.learning.domain.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A word at one place in a song. */
public record HeardWord(UUID entryId, UUID lineId) {

    /** @param most how many words it can still give */
    public record Song(UUID id, int most, List<HeardWord> words) {
    }

    /**
     * Random words, each at one of its places. The songs take turns, so that ten played songs are all heard from.
     *
     * @param without entries the learner already has
     * @return the words of each song; a song without any is there too
     */
    public static Map<UUID, List<HeardWord>> mixed(List<Song> songs, Set<UUID> without, int count, Random random) {
        Set<UUID> taken = new HashSet<>(without);
        Map<UUID, List<HeardWord>> candidates = new LinkedHashMap<>();
        Map<UUID, List<HeardWord>> picked = new LinkedHashMap<>();
        for (Song song : songs) {
            candidates.put(song.id(), shuffled(song.words(), random));
            picked.put(song.id(), new ArrayList<>());
        }
        int left = count;
        for (boolean found = true; found && left > 0; ) {
            found = false;
            for (Song song : songs) {
                List<HeardWord> words = candidates.get(song.id());
                words.removeIf(word -> taken.contains(word.entryId()));
                if (left > 0 && picked.get(song.id()).size() < song.most() && !words.isEmpty()) {
                    HeardWord word = words.removeFirst();
                    taken.add(word.entryId());
                    picked.get(song.id()).add(word);
                    left--;
                    found = true;
                }
            }
        }
        return picked;
    }

    /** A word the song repeats isn't more likely than another one. */
    private static List<HeardWord> shuffled(List<HeardWord> song, Random random) {
        Collection<List<HeardWord>> places = song.stream()
                .collect(Collectors.groupingBy(HeardWord::entryId, LinkedHashMap::new, Collectors.toList())).values();
        List<HeardWord> words = new ArrayList<>(places.stream().map(all -> all.get(random.nextInt(all.size()))).toList());
        Collections.shuffle(words, random);
        return words;
    }
}
