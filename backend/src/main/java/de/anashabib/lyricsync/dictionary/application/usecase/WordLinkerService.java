package de.anashabib.lyricsync.dictionary.application.usecase;

import de.anashabib.lyricsync.dictionary.LinkedWord;
import de.anashabib.lyricsync.dictionary.WordLinker;
import de.anashabib.lyricsync.dictionary.WordToLink;
import de.anashabib.lyricsync.dictionary.WordToLink.SplitVerb;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryLookupPort;
import de.anashabib.lyricsync.dictionary.domain.WordMatcher;
import de.anashabib.lyricsync.dictionary.domain.WordMatcher.Word;
import de.anashabib.lyricsync.dictionary.domain.model.Candidate;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Links a whole song with two queries, however many words it has. */
@Component
@RequiredArgsConstructor
class WordLinkerService implements WordLinker {

    private final DictionaryLookupPort dictionary;

    @Override
    public List<Optional<LinkedWord>> link(List<WordToLink> words) {
        Set<String> spellings = new LinkedHashSet<>();
        for (WordToLink word : words) {
            spellings.add(word.surface());
            spellings.add(word.lemma());
            verbOfParticiple(word).ifPresent(spellings::add);
            if (word.separable() != null) {
                spellings.add(word.separable().lemma());
                spellings.add(word.separable().verbSurface());
            }
        }
        Map<String, List<Candidate>> found = new HashMap<>(dictionary.findByForms(spellings));

        List<String> rebuilt = words.stream().filter(word -> word.separable() != null)
                .flatMap(word -> rebuilt(word.separable(), found)).distinct().toList();
        if (!rebuilt.isEmpty()) {
            found.putAll(dictionary.findByForms(rebuilt));
        }
        return words.stream().map(word -> linkOne(word, found)).toList();
    }

    private static Optional<LinkedWord> linkOne(WordToLink word, Map<String, List<Candidate>> found) {
        if (word.separable() != null) {
            Optional<LinkedWord> wholeVerb = Stream.concat(Stream.of(word.separable().lemma()), rebuilt(word.separable(), found))
                    .flatMap(lemma -> found.getOrDefault(lemma, List.of()).stream()
                            .filter(c -> c.partOfSpeech() == PartOfSpeech.VERB && c.lemma().equals(lemma)))
                    .findFirst().map(WordLinkerService::linked);
            if (wholeVerb.isPresent()) {
                return wholeVerb;
            }
            // unknown as one verb, so the two words mean what they say: weht … weg, or "ist still"
        }
        Gender gender = word.gender() == null ? null : Gender.valueOf(word.gender());
        Word surface = new Word(word.surface(), word.lemma(), word.universalTag(), gender, word.startsLine());
        Word lemma = new Word(word.lemma(), word.lemma(), word.universalTag(), gender, word.startsLine());
        List<Candidate> bySurface = found.getOrDefault(word.surface(), List.of());
        return WordMatcher.sameType(bySurface, surface)
                .or(() -> WordMatcher.sameType(found.getOrDefault(word.lemma(), List.of()), lemma))
                .or(() -> WordMatcher.anyType(bySurface, surface))
                .or(() -> verbOfParticiple(word).flatMap(verb -> found.getOrDefault(verb, List.of()).stream()
                        .filter(c -> c.partOfSpeech() == PartOfSpeech.VERB && c.lemma().equals(verb)).findFirst()))
                .map(WordLinkerService::linked);
    }

    /** rauschend is rauschen + d. The dictionary lists such words only if they have a meaning of their own. */
    private static Optional<String> verbOfParticiple(WordToLink word) {
        return word.universalTag().equals("ADJ") && word.lemma().endsWith("nd")
                ? Optional.of(word.lemma().substring(0, word.lemma().length() - 1)) : Optional.empty();
    }

    /** The guessed lemma can be wrong; the dictionary knows that "lachst" is "lachen", so aus + lachen. */
    private static Stream<String> rebuilt(SplitVerb verb, Map<String, List<Candidate>> found) {
        return found.getOrDefault(verb.verbSurface(), List.of()).stream()
                .filter(c -> c.partOfSpeech() == PartOfSpeech.VERB)
                .map(c -> verb.prefix().toLowerCase() + c.lemma())
                .sorted().distinct();
    }

    private static LinkedWord linked(Candidate c) {
        Gender gender = c.genderOfForm();
        return new LinkedWord(c.entryId(), c.lemma(), gender == null ? null : gender.name());
    }
}
