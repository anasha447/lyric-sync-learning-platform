package de.anashabib.lyricsync.dictionary.domain;

import de.anashabib.lyricsync.dictionary.domain.model.Candidate;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech.*;

/** Picks the entry a word most likely belongs to, out of all that share its spelling. */
public final class WordMatcher {

    /** What each Universal POS tag can be in the dictionary, best first: the two systems split words differently. */
    private static final Map<String, List<PartOfSpeech>> SAME_WORD_TYPE = Map.ofEntries(
            Map.entry("NOUN", List.of(NOUN, PROPER_NOUN)),
            Map.entry("PROPN", List.of(NOUN, PROPER_NOUN)),
            Map.entry("VERB", List.of(VERB)),
            Map.entry("AUX", List.of(VERB)),
            Map.entry("ADJ", List.of(ADJECTIVE, NUMERAL, ADVERB)),
            Map.entry("ADV", List.of(ADVERB, PARTICLE, ADJECTIVE)),
            Map.entry("ADP", List.of(PREPOSITION, CONTRACTION)),
            Map.entry("DET", List.of(DETERMINER, PRONOUN)),
            Map.entry("PRON", List.of(PRONOUN, DETERMINER)),
            Map.entry("NUM", List.of(NUMERAL)),
            Map.entry("SCONJ", List.of(CONJUNCTION)),
            Map.entry("CCONJ", List.of(CONJUNCTION)),
            Map.entry("PART", List.of(PARTICLE, ADVERB, PREPOSITION, CONJUNCTION)),
            Map.entry("INTJ", List.of(INTERJECTION, PARTICLE)));

    /** There are no word frequencies, but a common word has more meanings. */
    private static final Comparator<Candidate> MOST_COMMON = Comparator.comparingInt(c -> -c.meanings());

    private WordMatcher() {
    }

    /** The best entry of the word's own type, if there is one. */
    public static Optional<Candidate> sameType(Collection<Candidate> candidates, Word word) {
        List<PartOfSpeech> types = SAME_WORD_TYPE.getOrDefault(word.universalTag(), List.of());
        return possible(candidates, word)
                .filter(c -> types.contains(c.partOfSpeech()))
                .min(Comparator.<Candidate>comparingInt(c -> types.indexOf(c.partOfSpeech())).thenComparing(closest(word)));
    }

    /** The best entry of any type: the analysis can be wrong about the type, the spelling can't. */
    public static Optional<Candidate> anyType(Collection<Candidate> candidates, Word word) {
        return possible(candidates, word).min(MOST_COMMON.thenComparing(closest(word)));
    }

    private static Stream<Candidate> possible(Collection<Candidate> candidates, Word word) {
        boolean small = Character.isLowerCase(word.spelling().codePointAt(0));
        return candidates.stream().filter(c -> !small || !c.partOfSpeech().hasGender());
    }

    private static Comparator<Candidate> closest(Word word) {
        return Comparator
                // sie or Sie, but every line starts with a capital
                .<Candidate>comparingInt(c -> word.startsLine() || c.form().form().equals(word.spelling()) ? 0 : 1)
                .thenComparingInt(c -> word.gender() != null && word.gender() == c.genderOfForm() ? 0 : 1) // der or die See
                .thenComparingInt(c -> c.lemma().equals(word.lemma()) ? 0 : 1)
                .thenComparing(MOST_COMMON)
                .thenComparing(Candidate::lemma)
                .thenComparing(Candidate::entryId); // never a coin toss: the same song always gets the same links
    }

    /** What is known about the word that needs an entry. */
    public record Word(String spelling, String lemma, String universalTag, Gender gender, boolean startsLine) {
    }
}
