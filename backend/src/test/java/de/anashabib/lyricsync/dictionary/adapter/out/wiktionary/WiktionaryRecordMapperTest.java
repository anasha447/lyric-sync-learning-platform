package de.anashabib.lyricsync.dictionary.adapter.out.wiktionary;

import de.anashabib.lyricsync.dictionary.domain.model.DictionaryEntry;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Headword;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Variant;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** On real records from the German Wiktionary extract (kaikki.org, CC BY-SA), trimmed to the fields we read. */
class WiktionaryRecordMapperTest {

    private static final Path SAMPLE = Path.of("src/test/resources/dictionary/wiktionary-sample.jsonl");
    private static final List<SourceWord> WORDS = new WiktionaryFileSource(JsonMapper.shared()).read(SAMPLE).toList();

    @Test
    void aVerbBecomesAnEntryWithItsMeaningsAndForms() {
        Headword gehen = headword("gehen", PartOfSpeech.VERB, null);

        assertThat(gehen.entry().meanings()).first().isEqualTo("to go, to walk");
        assertThat(formsOf(gehen)).contains("gehen", "gehe", "geht", "ging", "gegangen");
    }

    @Test
    void auxiliariesAndTableLabelsAreNotForms() {
        // the conjugation table also lists "sein" (its auxiliary), "strong" and "de-conj"
        assertThat(formsOf(headword("gehen", PartOfSpeech.VERB, null)))
                .doesNotContain("sein", "strong", "de-conj", "7 strong");
    }

    @Test
    void splitFormsAreLeftOut() {
        // "rufe an" is two tokens in a line; the nlp-service joins them to "anrufen"
        assertThat(formsOf(headword("anrufen", PartOfSpeech.VERB, null)))
                .contains("anrufen", "angerufen", "anzurufen")
                .noneMatch(form -> form.contains(" "));
    }

    @Test
    void theSameSpellingWithAnotherGenderIsAnotherEntry() {
        assertThat(headword("Band", PartOfSpeech.NOUN, Gender.NEUTER).entry().meanings()).contains("tape, ribbon");
        assertThat(headword("Band", PartOfSpeech.NOUN, Gender.MASCULINE).entry().meanings())
                .first().asString().startsWith("volume");
        assertThat(headword("Band", PartOfSpeech.NOUN, Gender.FEMININE).entry().meanings())
                .containsExactly("modern music band");
    }

    @Test
    void aNounWithSeveralGendersGetsTheFirstOne() {
        // "Joghurt (Germany) m or (Austria, Switzerland, Southern Germany) n"
        assertThat(headword("Joghurt", PartOfSpeech.NOUN, Gender.MASCULINE).entry().meanings()).containsExactly("yogurt");
    }

    @Test
    void aPluralOnlyNounHasNoGender() {
        assertThat(headword("Leute", PartOfSpeech.NOUN, null).entry().meanings()).hasSize(1);
    }

    @Test
    void aFormKeepsTheTagsThatHoldForEveryUse() {
        Headword haus = headword("Haus", PartOfSpeech.NOUN, Gender.NEUTER);

        assertThat(form(haus, "Häusern").tags()).contains("dative", "plural");
        // so a later step can tell that das Blümlein isn't feminine like die Blume
        assertThat(form(haus, "Häuslein").tags()).contains("diminutive", "neuter");
        // nominative, dative and accusative: no single case holds
        assertThat(form(haus, "Haus").tags()).doesNotContain("nominative", "dative", "accusative");
    }

    @Test
    void aRecordThatOnlyPointsAtAnotherWordIsAVariantOfIt() {
        assertThat(variantOf("ging")).isEqualTo("gehen");
        assertThat(variantOf("gehn")).isEqualTo("gehen");
        assertThat(variantOf("lachst")).isEqualTo("lachen");
        assertThat(variantOf("Blümlein")).isEqualTo("Blume");
        assertThat(WORDS).noneMatch(word -> word instanceof Headword(DictionaryEntry entry, var forms)
                && Set.of("ging", "gehn", "lachst", "Blümlein").contains(entry.lemma()));
    }

    @Test
    void aVariantsOwnFormsPointAtTheSameWord() {
        Variant bluemlein = variant("Blümlein");
        assertThat(bluemlein.forms()).extracting(WordForm::form).contains("Blümlein", "Blümleins");
        assertThat(bluemlein.forms()).allSatisfy(form -> assertThat(form.tags()).contains("diminutive"));
    }

    @Test
    void aPronounDoesNotTakeInTheOthers() {
        // Wiktionary puts one table with all personal pronouns on the page of each
        assertThat(formsOf(headword("er", PartOfSpeech.PRONOUN, null))).contains("er").doesNotContain("mich", "uns", "sie");
        assertThat(WORDS).filteredOn(Variant.class::isInstance).extracting(w -> (Variant) w)
                .filteredOn(v -> v.lemma().equals("wir"))
                .allSatisfy(v -> assertThat(v.forms()).extracting(WordForm::form).doesNotContain("mich", "er"))
                .anySatisfy(v -> assertThat(v.forms()).extracting(WordForm::form).contains("uns"));
    }

    @Test
    void anObsoleteMeaningDoesNotMakeAFormAWordOfItsOwn() {
        assertThat(WORDS).filteredOn(Headword.class::isInstance)
                .noneMatch(w -> ((Headword) w).entry().lemma().equals("ihn"));
        assertThat(WORDS).filteredOn(Variant.class::isInstance).extracting(w -> (Variant) w)
                .anyMatch(v -> v.lemma().equals("er") && v.forms().getFirst().form().equals("ihn"));
    }

    @Test
    void functionWordsAreIncluded() {
        assertThat(headword("und", PartOfSpeech.CONJUNCTION, null).entry().meanings()).first().isEqualTo("and");
        assertThat(headword("auf", PartOfSpeech.PREPOSITION, null)).isNotNull();
        assertThat(formsOf(headword("der", PartOfSpeech.DETERMINER, null))).contains("der", "die", "das", "dem", "den");
    }

    @Test
    void aContractionIsAWordOfItsOwn() {
        assertThat(headword("am", PartOfSpeech.CONTRACTION, null).entry().meanings()).first().asString()
                .startsWith("contraction of an").contains("dem");
        assertThat(headword("im", PartOfSpeech.CONTRACTION, null).entry().meanings()).first().asString().contains("in the");
    }

    @Test
    void anAbbreviationIsNotAFormOfItsFirstWord() {
        // usw. = "und so weiter", which is no spelling of "und"
        assertThat(WORDS).filteredOn(Variant.class::isInstance).noneMatch(word -> ((Variant) word).lemma().equals("und"));
    }

    // --- helpers ---

    private static Headword headword(String lemma, PartOfSpeech pos, Gender gender) {
        return WORDS.stream()
                .filter(Headword.class::isInstance).map(Headword.class::cast)
                .filter(h -> h.entry().lemma().equals(lemma) && h.entry().partOfSpeech() == pos && h.entry().gender() == gender)
                .findFirst().orElseThrow(() -> new AssertionError("no entry " + lemma + " " + pos + " " + gender));
    }

    private static Variant variant(String form) {
        return WORDS.stream()
                .filter(Variant.class::isInstance).map(Variant.class::cast)
                .filter(v -> v.forms().stream().anyMatch(f -> f.form().equals(form)))
                .findFirst().orElseThrow(() -> new AssertionError("no variant " + form));
    }

    private static String variantOf(String form) {
        return variant(form).lemma();
    }

    private static List<String> formsOf(Headword word) {
        return word.forms().stream().map(WordForm::form).toList();
    }

    private static WordForm form(Headword word, String form) {
        return word.forms().stream().filter(f -> f.form().equals(form)).findFirst().orElseThrow();
    }
}
