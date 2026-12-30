package de.anashabib.lyricsync.dictionary.adapter.out.wiktionary;

import de.anashabib.lyricsync.dictionary.domain.model.DictionaryEntry;
import de.anashabib.lyricsync.dictionary.domain.model.KeyForms;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Headword;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Variant;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns one Wiktionary record into our terms. Knows the extract's field names and quirks, nothing else does. */
final class WiktionaryRecordMapper {

    // prefixes, letters, symbols and phrases aren't words in a line, so they're left out
    private static final Map<String, PartOfSpeech> PARTS_OF_SPEECH = Map.ofEntries(
            Map.entry("noun", PartOfSpeech.NOUN),
            Map.entry("name", PartOfSpeech.PROPER_NOUN),
            Map.entry("verb", PartOfSpeech.VERB),
            Map.entry("adj", PartOfSpeech.ADJECTIVE),
            Map.entry("adv", PartOfSpeech.ADVERB),
            Map.entry("prep", PartOfSpeech.PREPOSITION),
            Map.entry("postp", PartOfSpeech.PREPOSITION),
            Map.entry("conj", PartOfSpeech.CONJUNCTION),
            Map.entry("pron", PartOfSpeech.PRONOUN),
            Map.entry("article", PartOfSpeech.DETERMINER),
            Map.entry("det", PartOfSpeech.DETERMINER),
            Map.entry("num", PartOfSpeech.NUMERAL),
            Map.entry("particle", PartOfSpeech.PARTICLE),
            Map.entry("intj", PartOfSpeech.INTERJECTION),
            Map.entry("contraction", PartOfSpeech.CONTRACTION));

    /** Rows of an inflection table that aren't spellings of the word itself. */
    private static final Set<String> NOT_A_FORM = Set.of(
            "table-tags", "inflection-template", "auxiliary", "class", "error-unrecognized-form", "romanization");

    /** Meanings a learner rarely needs, so they go after the others. */
    private static final Set<String> UNUSUAL = Set.of("obsolete", "archaic", "dated", "historical", "rare", "uncommon");

    private static final Set<String> SHORTENED = Set.of("abbreviation", "initialism", "acronym");

    // some base forms carry a note: "laufen 'to run'", "Fall n"
    private static final Pattern NOTE_AFTER_LEMMA = Pattern.compile("\\s+(['\"“‘(].*|[mfnp])$");

    // "Joghurt (Germany) m or (Austria) n (strong, …)": the first gender after the word, without the notes
    private static final Pattern NOTE = Pattern.compile("\\([^()]*\\)");
    private static final Pattern GENDER = Pattern.compile("^\\s*([mfn])\\b");

    private WiktionaryRecordMapper() {
    }

    static List<SourceWord> map(JsonNode record) {
        String word = record.path("word").asString("");
        PartOfSpeech partOfSpeech = PARTS_OF_SPEECH.get(record.path("pos").asString(""));
        // a line's tokens are single words, so entries like "auf Wiedersehen" could never be found
        if (partOfSpeech == null || word.isBlank() || word.contains(" ")) {
            return List.of();
        }

        List<SourceWord> words = new ArrayList<>();
        Map<String, Set<String>> targets = variantTargets(record, partOfSpeech);
        // ihn is er; that it once also meant "them" is no reason to give it an entry of its own
        List<String> meanings = !targets.isEmpty() && onlyObsolete(record, partOfSpeech)
                ? List.of() : meanings(record, partOfSpeech);
        if (!meanings.isEmpty()) {
            Gender gender = partOfSpeech.hasGender() ? gender(record, word) : null;
            words.add(new Headword(new DictionaryEntry(word, partOfSpeech, gender, meanings),
                    keyForms(record, partOfSpeech, gender), usualMeanings(record, partOfSpeech), forms(record, word, Set.of())));
        }
        targets.forEach((lemma, tags) -> {
            if (!lemma.equals(word)) {
                // a word with its own meanings keeps its own forms; otherwise they belong to the other word too
                List<WordForm> forms = meanings.isEmpty()
                        ? forms(record, word, tags)
                        : List.of(new WordForm(word, tags));
                words.add(new Variant(lemma, partOfSpeech, forms));
            }
        });
        return words;
    }

    /** A noun without a gender is one that only exists in the plural. */
    private static KeyForms keyForms(JsonNode record, PartOfSpeech partOfSpeech, Gender gender) {
        List<JsonNode> senses = ownSenses(record, partOfSpeech);
        return switch (partOfSpeech) {
            case NOUN -> gender == null ? KeyForms.NONE : WiktionaryKeyForms.ofNoun(record, senses);
            case VERB -> WiktionaryKeyForms.ofVerb(record, senses);
            default -> KeyForms.NONE;
        };
    }

    private static int usualMeanings(JsonNode record, PartOfSpeech partOfSpeech) {
        return (int) ownSenses(record, partOfSpeech).stream()
                .filter(sense -> tags(sense).stream().noneMatch(UNUSUAL::contains)).count();
    }

    /** The senses that explain this word, not another one. */
    private static List<JsonNode> ownSenses(JsonNode record, PartOfSpeech partOfSpeech) {
        List<JsonNode> senses = new ArrayList<>();
        for (JsonNode sense : record.path("senses")) {
            if (!sense.path("glosses").isEmpty() && !pointsElsewhere(sense, partOfSpeech)) {
                senses.add(sense);
            }
        }
        return senses;
    }

    private static boolean onlyObsolete(JsonNode record, PartOfSpeech partOfSpeech) {
        for (JsonNode sense : record.path("senses")) {
            if (!pointsElsewhere(sense, partOfSpeech) && !tags(sense).contains("obsolete")
                    && !sense.path("glosses").path(0).asString("").startsWith("(obsolete)")) {
                return false;
            }
        }
        return true;
    }

    private static List<String> meanings(JsonNode record, PartOfSpeech partOfSpeech) {
        Set<String> usual = new LinkedHashSet<>();
        Set<String> unusual = new LinkedHashSet<>();
        for (JsonNode sense : ownSenses(record, partOfSpeech)) {
            JsonNode glosses = sense.path("glosses");
            // nested glosses go from general to specific: ["abrupt", "sudden, unforeseen"]
            String meaning = glosses.get(glosses.size() - 1).asString("").strip();
            if (!meaning.isEmpty()) {
                (tags(sense).stream().anyMatch(UNUSUAL::contains) ? unusual : usual).add(meaning);
            }
        }
        usual.addAll(unusual);
        return List.copyOf(usual);
    }

    /**
     * Whether the sense only sends the reader to another word. A contraction or abbreviation does that
     * too, but there the explanation is the meaning: am is "contraction of an + dem".
     */
    private static boolean pointsElsewhere(JsonNode sense, PartOfSpeech partOfSpeech) {
        return (sense.has("form_of") || sense.has("alt_of"))
                && partOfSpeech != PartOfSpeech.CONTRACTION
                && tags(sense).stream().noneMatch(SHORTENED::contains);
    }

    /** The words this record is only a form or an alternative spelling of, with the grammar given for it. */
    private static Map<String, Set<String>> variantTargets(JsonNode record, PartOfSpeech partOfSpeech) {
        Map<String, Set<String>> targets = new LinkedHashMap<>();
        for (JsonNode sense : record.path("senses")) {
            if (!pointsElsewhere(sense, partOfSpeech)) {
                continue;
            }
            for (String field : List.of("form_of", "alt_of")) {
                for (JsonNode target : sense.path(field)) {
                    String lemma = NOTE_AFTER_LEMMA.matcher(target.path("word").asString("").strip()).replaceFirst("");
                    if (!lemma.isEmpty() && !lemma.contains(" ")) {
                        targets.merge(lemma, tags(sense), WiktionaryRecordMapper::common);
                    }
                }
            }
        }
        return targets;
    }

    /** Every single-word spelling, each once, with the tags that all its uses share. */
    private static List<WordForm> forms(JsonNode record, String word, Set<String> inherited) {
        Map<String, Set<String>> forms = new LinkedHashMap<>();
        for (JsonNode node : record.path("forms")) {
            String form = node.path("form").asString("").strip();
            Set<String> tags = tags(node);
            // every personal pronoun carries the table of all of them, but mich is no spelling of er
            if (tags.contains("personal") && tags.contains("pronoun") && !form.equals(word)) {
                continue;
            }
            // "rufe an" is two tokens in a line, and the nlp-service joins those
            if (!form.isEmpty() && !form.contains(" ") && !form.equals("-") && tags.stream().noneMatch(NOT_A_FORM::contains)) {
                forms.merge(form, tags, WiktionaryRecordMapper::common);
            }
        }
        forms.putIfAbsent(word, Set.of());
        return forms.entrySet().stream().map(e -> {
            Set<String> tags = new TreeSet<>(e.getValue());
            tags.addAll(inherited);
            return new WordForm(e.getKey(), tags);
        }).toList();
    }

    private static Gender gender(JsonNode record, String word) {
        for (JsonNode template : record.path("head_templates")) {
            String heading = template.path("expansion").asString("");
            if (heading.startsWith(word)) {
                heading = heading.substring(word.length());
            }
            for (String previous = ""; !previous.equals(heading); ) { // notes can be nested
                previous = heading;
                heading = NOTE.matcher(heading).replaceAll(" ");
            }
            Matcher matcher = GENDER.matcher(heading);
            if (matcher.find()) {
                return switch (matcher.group(1)) {
                    case "m" -> Gender.MASCULINE;
                    case "f" -> Gender.FEMININE;
                    default -> Gender.NEUTER;
                };
            }
        }
        return null;
    }

    static Set<String> tags(JsonNode node) {
        Set<String> tags = new TreeSet<>();
        for (JsonNode tag : node.path("tags")) {
            String name = tag.asString("");
            if (!name.equals("form-of") && !name.equals("alt-of")) {
                tags.add(name);
            }
        }
        return tags;
    }

    private static Set<String> common(Set<String> one, Set<String> other) {
        Set<String> common = new TreeSet<>(one);
        common.retainAll(other);
        return common;
    }
}
