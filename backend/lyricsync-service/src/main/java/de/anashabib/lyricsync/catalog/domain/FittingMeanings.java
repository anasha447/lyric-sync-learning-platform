package de.anashabib.lyricsync.catalog.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Finds the meanings of a word that fit its line, by looking for them in the line's English translation. It compares
 * words, so a free translation can hide the right meaning. Then the dictionary's order stays.
 */
public final class FittingMeanings {

    private static final int SHOWN = 3;
    /** "slice (e.g. of bread)" helps, a whole sentence in brackets doesn't. */
    private static final int LONGEST_NOTE = 30;

    /** They say nothing about the meaning. */
    private static final Set<String> FILLERS = Set.of("to", "a", "an", "the", "someone", "somebody", "something", "one", "oneself", "be");
    /** Needed for a match, but they make none better: "to sleep on something" isn't closer than "to sleep". */
    private static final Set<String> SMALL = Set.of("on", "in", "at", "of", "for", "by", "with", "from", "up", "out", "off", "as", "it");

    /** Common words whose forms no rule leads back to the base form. */
    private static final Map<String, String> IRREGULAR = irregular("""
            be am is are was were been being 'm 're, have has had, do does did done, go goes went gone going, come came, get got gotten,
            give gave given, take took taken, make made, bring brought, think thought, know knew known, see saw seen, say said,
            tell told, find found, feel felt, leave left, lose lost, hold held, keep kept, stand stood, understand understood,
            fall fell fallen, fly flew flown, sing sang sung, sleep slept, dream dreamt, speak spoke spoken, break broke broken,
            write wrote written, forget forgot forgotten, run ran, sit sat, lie lay lain lying, die died dying, stay stayed, meet met,
            pay paid, send sent, show shown, grow grew grown, blow blew blown, throw threw thrown, draw drew drawn, wear wore worn,
            bear bore borne, begin began begun, drink drank drunk, swim swam swum, rise rose risen, drive drove driven,
            ride rode ridden, hide hid hidden, shine shone, win won, build built, buy bought, catch caught, fight fought, teach taught,
            seek sought, hear heard, mean meant, lead led, wake woke woken, choose chose chosen, become became, sell sold,
            child children, man men, woman women, foot feet, tooth teeth, leaf leaves, life lives, not n't, will 'll won, can ca""");

    private static final String TO_BE = "to be";
    private static final Pattern IS = Pattern.compile("(?i)\\b(be|am|is|are|was|were|been|being)\\b|['’](m|re|s)\\b");

    private FittingMeanings() {
    }

    /**
     * Up to three of the meanings, unchanged: the best match first, the others in the dictionary's order.
     *
     * @param translation the line in English, or null
     */
    public static List<String> choose(List<String> meanings, String translation) {
        if (translation == null || meanings.size() < 2) {
            return first(meanings);
        }
        Set<String> line = new HashSet<>(words(translation));
        if (IS.matcher(translation).find()) {
            line.add(TO_BE);
        }
        String best = null;
        int most = 0;
        for (String meaning : meanings) {
            int match = match(meaning, line);
            if (match > most) { // of two equal matches the more important meaning wins
                best = meaning;
                most = match;
            }
        }
        String fitting = best;
        return fitting == null ? first(meanings) : Stream.concat(Stream.of(fitting),
                meanings.stream().filter(meaning -> !meaning.equals(fitting))).limit(SHOWN).toList();
    }

    /** What a learner reads: without long notes, unless a meaning would be empty or look like another one. */
    public static List<String> shorten(List<String> meanings) {
        List<String> brief = meanings.stream().map(meaning -> withoutNotes(meaning, LONGEST_NOTE)).toList();
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < meanings.size(); i++) {
            String text = brief.get(i);
            boolean unclear = text.isEmpty() || brief.stream().filter(text::equals).count() > 1;
            shown.add(unclear ? meanings.get(i) : text);
        }
        return List.copyOf(shown);
    }

    private static List<String> first(List<String> meanings) {
        return meanings.stream().limit(SHOWN).toList();
    }

    /** "to bring, to fetch" offers two translations. One counts only if the line has all of it; a longer one says more. */
    private static int match(String meaning, Set<String> line) {
        if (meaning.equals("to be")) { // nearly every line has an "is", so only sein itself may count it
            return line.contains(TO_BE) ? 1 : 0;
        }
        return Arrays.stream(withoutNotes(meaning, 0).split("[,;:/]"))
                .map(FittingMeanings::words)
                .filter(words -> !words.isEmpty() && line.containsAll(words))
                .mapToInt(words -> Math.max(1, (int) words.stream().filter(word -> !SMALL.contains(word)).count())).max().orElse(0);
    }

    private static List<String> words(String text) {
        return Arrays.stream(text.toLowerCase().replace('’', '\'').replace("n't", " n't").replace("'ll", " 'll").split("[^\\p{L}']+"))
                .filter(word -> !word.isBlank())
                .map(FittingMeanings::baseForm)
                .filter(word -> !FILLERS.contains(word))
                .toList();
    }

    /** Not always a real word, but the same for all forms: love, loves, loved and loving are "lov". */
    private static String baseForm(String word) {
        String base = word.replaceAll("^'+(?!ll)|'s$|'+$", "");
        if (IRREGULAR.containsKey(base)) {
            base = IRREGULAR.get(base);
        } else if (base.length() > 3) {
            base = base.replaceFirst("(?<=[^s])s$", "").replaceFirst("(?<=\\p{L}{3})(ed|ing)$", "")
                    .replaceFirst("([bdgmnprt])\\1$", "$1");
        }
        return base.length() > 3 ? base.replaceFirst("ie?$|y$", "i").replaceFirst("e$", "") : base;
    }

    /** Leaves out every (…) and […] longer than allowed, also when brackets contain brackets. */
    private static String withoutNotes(String meaning, int allowed) {
        StringBuilder text = new StringBuilder();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < meaning.length(); i++) {
            char c = meaning.charAt(i);
            if (c == '(' || c == '[') {
                if (depth++ == 0) {
                    start = i;
                }
            } else if ((c == ')' || c == ']') && depth > 0) {
                if (--depth == 0 && i - start - 1 <= allowed) {
                    text.append(meaning, start, i + 1);
                }
            } else if (depth == 0) {
                text.append(c);
            }
        }
        if (depth > 0) {
            return meaning; // a bracket that never closes: better too much than half a sentence
        }
        return text.toString().replaceAll("\\s+", " ").replaceAll(" (?=[,;.:])", "").strip();
    }

    private static Map<String, String> irregular(String table) {
        Map<String, String> bases = new HashMap<>();
        for (String row : table.split(",")) {
            String[] forms = row.strip().split("\\s+");
            Arrays.stream(forms).forEach(form -> bases.putIfAbsent(form, forms[0]));
        }
        return Map.copyOf(bases);
    }
}
