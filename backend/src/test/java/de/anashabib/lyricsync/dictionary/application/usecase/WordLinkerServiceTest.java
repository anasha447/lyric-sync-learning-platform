package de.anashabib.lyricsync.dictionary.application.usecase;

import de.anashabib.lyricsync.dictionary.LinkedWord;
import de.anashabib.lyricsync.dictionary.WordToLink;
import de.anashabib.lyricsync.dictionary.WordToLink.SplitVerb;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryLookupPort;
import de.anashabib.lyricsync.dictionary.domain.model.Candidate;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static de.anashabib.lyricsync.dictionary.domain.model.enums.Gender.*;
import static de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech.*;
import static org.assertj.core.api.Assertions.assertThat;

class WordLinkerServiceTest {

    private final List<Candidate> dictionary = new ArrayList<>();
    private int queries;
    private final DictionaryLookupPort lookup = spellings -> {
        queries++;
        return spellings.stream().distinct().collect(Collectors.toMap(s -> s, s -> dictionary.stream()
                .filter(c -> c.form().form().equalsIgnoreCase(s)).toList()));
    };
    private final WordLinkerService linker = new WordLinkerService(lookup);

    @Test
    void aFormLeadsToItsWordEvenIfTheGuessedLemmaIsWrong() {
        entry("können", VERB, null, "können", "könntest");
        assertThat(link(word("könntest", "könnteen", "AUX"))).contains("können");
    }

    @Test
    void theWordTypeDecidesBetweenEqualSpellings() {
        entry("Liebe", NOUN, FEMININE, "Liebe");
        entry("lieben", VERB, null, "lieben", "liebe");
        entry("lieb", ADJECTIVE, null, "lieb", "liebe");

        assertThat(link(word("Liebe", "Liebe", "NOUN"))).contains("Liebe");
        assertThat(link(word("liebe", "lieben", "VERB"))).contains("lieben");
        assertThat(link(word("liebe", "lieb", "ADJ"))).contains("lieb");
        assertThat(link(word("Liebe", "lieben", "VERB"))).as("at the start of a line").contains("lieben");
    }

    @Test
    void anAdverbThatTheAnalysisTakesForAnAdjectiveIsNotAVerb() {
        entry("heuen", VERB, null, "heuen", "heut");
        entry("heute", ADVERB, null, "heute", "heut");

        assertThat(link(word("heut", "heut", "ADJ"))).contains("heute");
    }

    @Test
    void theSentencesGenderDecidesBetweenEqualNouns() {
        entry("See", NOUN, FEMININE, "See");
        entry("See", NOUN, MASCULINE, "See");

        assertThat(linkFully(noun("See", "See", "MASCULINE")).orElseThrow().gender()).isEqualTo("MASCULINE");
        assertThat(linkFully(noun("See", "See", "FEMININE")).orElseThrow().gender()).isEqualTo("FEMININE");
    }

    @Test
    void aPluralGetsTheGenderOfItsNoun() {
        entry("Haus", NOUN, NEUTER, "Haus", "Häuser");
        LinkedWord link = linkFully(noun("Häuser", "Haus", null)).orElseThrow(); // a plural shows no gender
        assertThat(link.lemma()).isEqualTo("Haus");
        assertThat(link.gender()).isEqualTo("NEUTER");
    }

    @Test
    void aDiminutiveIsNeuterWhateverItsNounIs() {
        dictionary.add(new Candidate(UUID.randomUUID(), new WordForm("Röslein", Set.of("diminutive", "neuter")),
                "Rose", NOUN, FEMININE, 1));
        assertThat(linkFully(noun("Röslein", "Röslein", "NEUTER")).orElseThrow().gender()).isEqualTo("NEUTER");
    }

    @Test
    void bothHalvesOfASplitVerbLeadToTheWholeVerb() {
        entry("rufen", VERB, null, "rufen", "rufe");
        entry("anrufen", VERB, null, "anrufen");
        entry("an", PREPOSITION, null, "an");
        SplitVerb split = new SplitVerb("anrufen", "rufe", "an");

        assertThat(link(half("rufe", "rufen", "VERB", split))).contains("anrufen");
        assertThat(link(half("an", "an", "ADP", split))).contains("anrufen");
    }

    @Test
    void aWronglyGuessedSplitVerbIsRebuiltFromTheDictionary() {
        entry("lachen", VERB, null, "lachen", "lachst");
        entry("auslachen", VERB, null, "auslachen");
        assertThat(link(half("lachst", "lachsten", "VERB", new SplitVerb("auslachsten", "lachst", "aus"))))
                .contains("auslachen");
    }

    @Test
    void halvesOfAnUnknownSplitVerbAreLinkedOnTheirOwn() {
        entry("sein", VERB, null, "sein", "ist");
        entry("still", ADJECTIVE, null, "still");
        SplitVerb split = new SplitVerb("stillsein", "ist", "still"); // "der See ist still" is no split verb
        assertThat(link(half("ist", "sein", "AUX", split))).contains("sein");
        assertThat(link(half("still", "still", "ADV", split))).contains("still");
    }

    @Test
    void anUnlistedSpellingFallsBackToTheLemma() {
        entry("träumen", VERB, null, "träumen");
        assertThat(link(word("träumt'", "träumen", "VERB"))).contains("träumen");
    }

    @Test
    void aWrongWordTypeStillFindsTheSpelling() {
        entry("nur", ADVERB, null, "nur");
        assertThat(link(word("nur", "nur", "X"))).contains("nur");
    }

    @Test
    void aCapitalLetterMeansNothingAtTheStartOfALine() {
        entry("sie", PRONOUN, null, "sie");
        entry("Sie", PRONOUN, null, "Sie");
        assertThat(link(new WordToLink("Sie", "sie", "PRON", null, true, null))).contains("sie");
        assertThat(link(new WordToLink("Sie", "sie", "PRON", null, false, null))).as("können Sie …").contains("Sie");
    }

    @Test
    void aSmallLetterIsNeverANoun() {
        entry("I", NOUN, NEUTER, "I");
        assertThat(link(word("i", "i", "PROPN"))).isEmpty();
    }

    @Test
    void anOrdinaryNounWinsOverAFamilyName() {
        entry("Bach", PROPER_NOUN, MASCULINE, "Bach");
        entry("Bach", NOUN, MASCULINE, "Bach");
        UUID brook = dictionary.getLast().entryId();
        assertThat(linkFully(word("Bach", "Bach", "PROPN")).orElseThrow().entryId()).isEqualTo(brook);
    }

    @Test
    void anUnclearWordTypeLeadsToTheMoreCommonWord() {
        entry("Muss", NOUN, NEUTER, "Muss");
        dictionary.add(new Candidate(UUID.randomUUID(), new WordForm("muss", Set.of()), "müssen", VERB, null, 3));
        assertThat(link(new WordToLink("Muss", "Muss", "X", null, true, null))).contains("müssen");
    }

    @Test
    void inIsThePrepositionAndAmTheContraction() {
        entry("in", CONTRACTION, null, "in");
        entry("in", PREPOSITION, null, "in");
        UUID preposition = dictionary.getLast().entryId();
        entry("am", CONTRACTION, null, "am");
        assertThat(linkFully(word("in", "in", "ADP")).orElseThrow().entryId()).isEqualTo(preposition);
        assertThat(link(word("am", "an", "ADP"))).contains("am");
    }

    @Test
    void aPresentParticipleLeadsToItsVerb() {
        entry("rauschen", VERB, null, "rauschen");
        assertThat(link(word("rauschenden", "rauschend", "ADJ"))).contains("rauschen");
        assertThat(link(word("blind", "blind", "ADJ"))).isEmpty();
    }

    @Test
    void namesAndSlangWithoutAnEntryAreUnmatched() {
        assertThat(link(word("Annabell", "Annabell", "PROPN"))).isEmpty();
        assertThat(link(word("yolo", "yolo", "INTJ"))).isEmpty();
    }

    @Test
    void answersInOrderWithTwoQueriesForAWholeSong() {
        entry("Haus", NOUN, NEUTER, "Haus");
        entry("rufen", VERB, null, "rufen", "rufe");
        entry("anrufen", VERB, null, "anrufen");
        List<WordToLink> song = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            song.addAll(List.of(word("yolo", "yolo", "X"), noun("Haus", "Haus", null),
                    half("rufe", "rufen", "VERB", new SplitVerb("anrufen", "rufe", "an"))));
        }

        List<Optional<LinkedWord>> links = linker.link(song);

        assertThat(links).hasSize(300);
        assertThat(links.subList(297, 300)).extracting(l -> l.map(LinkedWord::lemma).orElse("-"))
                .containsExactly("-", "Haus", "anrufen");
        assertThat(queries).isEqualTo(2);
    }

    // --- helpers ---

    private void entry(String lemma, PartOfSpeech partOfSpeech, Gender gender, String... forms) {
        UUID id = UUID.randomUUID();
        for (String form : forms) {
            dictionary.add(new Candidate(id, new WordForm(form, Set.of()), lemma, partOfSpeech, gender, 1));
        }
    }

    private Optional<String> link(WordToLink word) {
        return linkFully(word).map(LinkedWord::lemma);
    }

    private Optional<LinkedWord> linkFully(WordToLink word) {
        return linker.link(List.of(word)).getFirst();
    }

    private static WordToLink word(String surface, String lemma, String tag) {
        return new WordToLink(surface, lemma, tag, null, false, null);
    }

    private static WordToLink noun(String surface, String lemma, String gender) {
        return new WordToLink(surface, lemma, "NOUN", gender, false, null);
    }

    private static WordToLink half(String surface, String lemma, String tag, SplitVerb split) {
        return new WordToLink(surface, lemma, tag, null, false, split);
    }
}
