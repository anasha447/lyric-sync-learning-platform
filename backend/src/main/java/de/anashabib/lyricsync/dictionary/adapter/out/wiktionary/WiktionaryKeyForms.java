package de.anashabib.lyricsync.dictionary.adapter.out.wiktionary;

import de.anashabib.lyricsync.dictionary.domain.model.KeyForms;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Auxiliary;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Finds the plural or the tenses in a Wiktionary record. The heading and the inflection table both name
 * them, the common one first. A form with any further tag, such as "rare" or "poetic", isn't taken.
 */
final class WiktionaryKeyForms {

    private static final Set<String> PLURAL = Set.of("plural");
    private static final Set<String> PLURAL_IN_TABLE = Set.of("definite", "nominative", "plural");
    // "der Deutsche" is declined like an adjective, so its heading names this one too: die Deutschen
    private static final Set<String> PLURAL_WITH_ARTICLE = Set.of("definite", "plural");

    private static final Set<String> PRESENT = Set.of("present", "singular", "third-person");
    private static final Set<String> PRESENT_IN_TABLE = Set.of("indicative", "present", "singular", "third-person");
    private static final Set<String> PAST = Set.of("past");
    private static final Set<String> PAST_IN_TABLE = Set.of("indicative", "preterite", "singular", "third-person");
    private static final Set<String> PARTICIPLE = Set.of("participle", "past");

    private static final Pattern ONE_WORD = Pattern.compile("\\p{L}[\\p{L}'’-]*");
    private static final Pattern VERB = Pattern.compile("\\p{L}[\\p{L}'’-]*( \\p{L}+)?"); // ruft an

    private WiktionaryKeyForms() {
    }

    static KeyForms ofNoun(JsonNode record, List<JsonNode> senses) {
        if (senses.stream().allMatch(sense -> has(sense, "uncountable"))) {
            return KeyForms.NONE;
        }
        for (String form : tagged(record, PLURAL_WITH_ARTICLE)) {
            if (form.startsWith("die ") && ONE_WORD.matcher(form.substring(4)).matches()) {
                return KeyForms.ofNoun(form.substring(4));
            }
        }
        List<String> heading = tagged(record, PLURAL);
        List<String> table = tagged(record, PLURAL_IN_TABLE);
        List<String> unusual = unusualPlurals(record);
        return KeyForms.ofNoun((heading.isEmpty() ? table : heading).stream()
                .filter(form -> ONE_WORD.matcher(form).matches())
                // tables are partly generated, and a few are wrong: Seehünde. So the two must agree
                .filter(form -> heading.isEmpty() || table.isEmpty() || table.contains(form))
                .filter(form -> !unusual.contains(form))
                .findFirst().orElse(null));
    }

    static KeyForms ofVerb(JsonNode record, List<JsonNode> senses) {
        Set<Auxiliary> auxiliaries = EnumSet.noneOf(Auxiliary.class);
        for (String auxiliary : tagged(record, Set.of("auxiliary"))) {
            switch (auxiliary) {
                case "haben" -> auxiliaries.add(Auxiliary.HABEN);
                case "sein" -> auxiliaries.add(Auxiliary.SEIN);
                default -> { } // "haben or sein" sums up the other two
            }
        }
        return KeyForms.ofVerb(
                has(senses.getFirst(), "impersonal"),
                senses.stream().allMatch(sense -> has(sense, "reflexive")),
                first(record, VERB, PRESENT, PRESENT_IN_TABLE),
                first(record, VERB, PAST, PAST_IN_TABLE),
                first(record, ONE_WORD, PARTICIPLE, PARTICIPLE),
                auxiliaries);
    }

    private static String first(JsonNode record, Pattern shape, Set<String> inHeading, Set<String> inTable) {
        List<String> forms = new ArrayList<>(tagged(record, inHeading));
        forms.addAll(tagged(record, inTable));
        return forms.stream().filter(form -> shape.matcher(form).matches()).findFirst().orElse(null);
    }

    /** The forms with exactly these tags, in the record's order. */
    private static List<String> tagged(JsonNode record, Set<String> tags) {
        List<String> forms = new ArrayList<>();
        for (JsonNode node : record.path("forms")) {
            if (WiktionaryRecordMapper.tags(node).equals(tags)) {
                forms.add(node.path("form").asString("").strip());
            }
        }
        return forms;
    }

    /** The table can lose what the heading says: Mannen is "rare or poetic". */
    private static List<String> unusualPlurals(JsonNode record) {
        List<String> forms = new ArrayList<>();
        for (JsonNode node : record.path("forms")) {
            Set<String> tags = WiktionaryRecordMapper.tags(node);
            if (tags.contains("plural") && tags.size() > 1 && !tags.contains("nominative") && !tags.contains("definite")) {
                forms.add(node.path("form").asString("").strip());
            }
        }
        return forms;
    }

    private static boolean has(JsonNode sense, String tag) {
        return WiktionaryRecordMapper.tags(sense).contains(tag);
    }
}
