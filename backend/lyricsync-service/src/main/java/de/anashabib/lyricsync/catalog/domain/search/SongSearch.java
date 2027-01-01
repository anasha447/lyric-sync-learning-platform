package de.anashabib.lyricsync.catalog.domain.search;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What a person typed into the search field, taken apart: "A2 Stille Nacht" asks for two words at one level.
 *
 * @param levels empty for every level
 * @param words  only letters and digits, so they are safe inside a LIKE pattern
 */
public record SongSearch(Set<CefrLevel> levels, List<String> words) {

    private static final Pattern BETWEEN_WORDS = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern LEVEL = Pattern.compile("(?i)[ab][12]");
    private static final int MAX_WORDS = 8;

    public SongSearch {
        levels = Set.copyOf(levels);
        words = List.copyOf(words);
    }

    /** @param chosen the level chosen next to the search field, or null; a typed level wins over it */
    public static SongSearch of(String typed, CefrLevel chosen) {
        Collection<CefrLevel> levels = EnumSet.noneOf(CefrLevel.class);
        List<String> words = new ArrayList<>();
        for (String part : BETWEEN_WORDS.split(typed)) {
            if (LEVEL.matcher(part).matches()) {
                levels.add(CefrLevel.fromCode(part));
            } else if (!part.isEmpty() && words.size() < MAX_WORDS) {
                words.add(part);
            }
        }
        if (levels.isEmpty() && !words.isEmpty() && chosen != null) {
            levels.add(chosen);
        }
        return new SongSearch(Set.copyOf(levels), words);
    }

    public boolean isEmpty() {
        return levels.isEmpty() && words.isEmpty();
    }

    public String text() {
        return String.join(" ", words);
    }
}
