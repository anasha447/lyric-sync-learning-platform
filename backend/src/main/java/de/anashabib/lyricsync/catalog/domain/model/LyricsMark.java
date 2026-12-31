package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Words in the lyrics that may be misheard. It counts for every line with this text.
 *
 * @param start       where the wrong words start in the line
 * @param suggestions at most three, possibly none: the place alone is worth listening to
 * @param decision    null while open
 * @param correction  what the admin heard; set exactly when accepted
 * @param wholeLine   the correction replaces the line, not only the wrong words
 */
public record LyricsMark(UUID id, String line, int start, String wrong, List<String> suggestions, String reason,
                         MarkDecision decision, String correction, boolean wholeLine) {

    private static final int MAX_SUGGESTIONS = 3;
    private static final int MAX_TEXT = 200;

    /** @return nothing if the words aren't in the line, or if nothing would change */
    public static Optional<LyricsMark> found(String line, String wrong, List<String> suggestions, String reason) {
        String words = tidy(wrong);
        List<String> others = suggestions.stream().map(LyricsMark::tidy)
                .filter(text -> !text.isEmpty() && text.length() <= MAX_TEXT && !text.equals(words))
                .distinct().limit(MAX_SUGGESTIONS).toList();
        int start = placeOf(words, line);
        if (start < 0 || others.isEmpty() && !suggestions.isEmpty()) {
            return Optional.empty();
        }
        // "Ich schlafe allein" -> "Ich laufe allein" is about one word
        List<List<String>> all = others.stream().map(text -> List.of(text.split(" +"))).toList();
        List<String> own = List.of(line.substring(start, start + words.length()).split(" "));
        int front = others.isEmpty() ? 0 : common(own, all, false);
        int back = others.isEmpty() ? 0 : common(own.subList(front, own.size()),
                all.stream().map(text -> text.subList(front, text.size())).toList(), true);
        int skipped = own.subList(0, front).stream().mapToInt(word -> word.length() + 1).sum();
        return Optional.of(new LyricsMark(UUID.randomUUID(), line, start + skipped,
                String.join(" ", own.subList(front, own.size() - back)),
                all.stream().map(text -> String.join(" ", text.subList(front, text.size() - back))).toList(),
                reason.substring(0, Math.min(reason.length(), MAX_TEXT)), null, null, false));
    }

    /** The line with all accepted corrections of its marks. */
    public static String correct(String line, List<LyricsMark> accepted) {
        Optional<LyricsMark> whole = accepted.stream().filter(LyricsMark::wholeLine).findFirst();
        if (whole.isPresent()) {
            return whole.get().correction();
        }
        StringBuilder text = new StringBuilder(line);
        accepted.stream().sorted(Comparator.comparingInt(LyricsMark::start).reversed()) // so the earlier places stay right
                .forEach(mark -> text.replace(mark.start(), mark.end(), mark.correction()));
        return text.toString();
    }

    public boolean overlaps(LyricsMark other) {
        return line.equals(other.line) && start < other.end() && other.start < end();
    }

    public int end() {
        return start + wrong.length();
    }

    private static String tidy(String text) {
        return text.strip().replaceAll("[,.;:!?]+$", "");
    }

    /** Whole words only: "in" isn't in "singt". */
    private static int placeOf(String words, String line) {
        if (words.isEmpty()) {
            return -1;
        }
        for (int at = line.indexOf(words); at >= 0; at = line.indexOf(words, at + 1)) {
            int end = at + words.length();
            if ((at == 0 || !Character.isLetter(line.charAt(at - 1)))
                    && (end == line.length() || !Character.isLetter(line.charAt(end)))) {
                return at;
            }
        }
        return -1;
    }

    /** How many words all texts share with ours at one end; at least one word stays everywhere. */
    private static int common(List<String> own, List<List<String>> others, boolean atTheEnd) {
        int shortest = Math.min(own.size(), others.stream().mapToInt(List::size).min().orElse(0));
        int count = 0;
        while (count < shortest - 1) {
            int i = count;
            String word = own.get(atTheEnd ? own.size() - 1 - i : i);
            if (!others.stream().allMatch(text -> text.get(atTheEnd ? text.size() - 1 - i : i).equals(word))) {
                break;
            }
            count++;
        }
        return count;
    }
}
