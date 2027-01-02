package de.anashabib.lyricsync.learning.application.usecase;
import de.anashabib.lyricsync.catalog.PublishedLines.Clip;
import de.anashabib.lyricsync.catalog.PublishedLines.WordPlace;
import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.dictionary.WordMeanings.Word;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.learning.application.port.in.SavedWordsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult.Outcome;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult;
import de.anashabib.lyricsync.learning.application.port.in.dto.SavedWordDetails;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.SavedWordStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.SavedWord;
import de.anashabib.lyricsync.learning.domain.model.WordSearch;
import de.anashabib.lyricsync.learning.domain.model.enums.WordKind;
import de.anashabib.lyricsync.learning.domain.model.enums.WordOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class SavedWordsService implements SavedWordsUseCase {

    private final SavedWordStore savedWords;
    private final LearnerStore learners;
    private final PublishedLines lines;
    private final WordMeanings dictionary;
    private final ReviewCards reviewCards;

    @Override
    public SaveResult save(UUID accountId, UUID tokenId) {
        WordPlace place = lines.placeOf(tokenId).orElse(null);
        if (place == null) {
            return SaveResult.nothing(Outcome.UNKNOWN_WORD);
        }
        if (place.entryId() == null) {
            return SaveResult.nothing(Outcome.NOT_IN_DICTIONARY);
        }
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now)); // the news about the account can be slower than its first click
        Learner learner = learners.getToChange(accountId);
        UUID newId = UUID.randomUUID();
        UUID id = savedWords.add(accountId, place.entryId(), newId, now);
        boolean newLine = savedWords.addSighting(id, place.songId(), place.lineId(), now);
        reviewCards.saved(learner, place.entryId(), place.songId(), now);

        Outcome outcome = id.equals(newId) ? Outcome.SAVED : newLine ? Outcome.LINE_ADDED : Outcome.ALREADY_SAVED;
        return new SaveResult(outcome, details(savedWords.find(accountId, id).stream().toList()).getFirst());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SavedWordDetails> list(UUID accountId, WordSearch search, int page) {
        int skip = page * Page.SIZE;
        if (search.showsAll() && search.order() == WordOrder.NEWEST) {
            return Page.of(details(savedWords.find(accountId, skip, Page.SIZE)), page, savedWords.count(accountId));
        }
        // the words belong to the dictionary module, so its database can't search our list; one learner's words are few
        List<SavedWord> all = savedWords.findAll(accountId);
        Map<UUID, Word> words = dictionary.of(all.stream().map(SavedWord::entryId).toList());
        List<SavedWord> found = switch (search.order()) {
            case NEWEST -> all;
            case OLDEST -> all.reversed();
            case MOST_HEARD -> all.stream().sorted(Comparator.comparingInt((SavedWord word) -> word.lineIds().size()).reversed()).toList();
        };
        found = found.stream().filter(word -> words.containsKey(word.entryId()) && fits(search, words.get(word.entryId()))).toList();
        return Page.of(details(found.stream().skip(skip).limit(Page.SIZE).toList(), words), page, found.size());
    }

    private static boolean fits(WordSearch search, Word word) {
        return search.finds(WordKind.of(word.partOfSpeech(), word.gender()), word.lemma(), word.meanings());
    }

    @Override
    public boolean remove(UUID accountId, UUID savedWordId) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        learners.getToChange(accountId);
        return savedWords.find(accountId, savedWordId).map(word -> {
            reviewCards.removed(accountId, word.entryId(), now);
            return savedWords.remove(accountId, savedWordId);
        }).orElse(false);
    }

    /** One question to the dictionary and one to the catalog, however many words there are. */
    private List<SavedWordDetails> details(List<SavedWord> saved) {
        return details(saved, dictionary.of(saved.stream().map(SavedWord::entryId).toList()));
    }

    private List<SavedWordDetails> details(List<SavedWord> saved, Map<UUID, Word> words) {
        Map<UUID, Clip> visible = lines.clips(saved.stream().flatMap(word -> word.lineIds().stream()).distinct().toList());
        return saved.stream()
                .filter(word -> words.containsKey(word.entryId())) // imports never delete an entry, but a person could
                .map(word -> details(word, words.get(word.entryId()), visible))
                .toList();
    }

    private static SavedWordDetails details(SavedWord saved, Word word, Map<UUID, Clip> visible) {
        Optional<Clip> heard = saved.lineIds().stream().map(visible::get).filter(Objects::nonNull).findFirst();
        return new SavedWordDetails(saved.id(), word.lemma(), word.partOfSpeech(), word.gender(),
                heard.map(clip -> clip.line().meaningsOf(saved.entryId(), word.meanings())).orElseGet(() -> PublishedLines.meaningsWithoutLine(word.meanings())),
                word.forms().plural(), word.forms().present(), word.forms().past(), word.forms().perfect(),
                saved.lineIds().size(), saved.savedAt(), heard.map(clip -> PlayableLine.of(clip, saved.entryId())).orElse(null));
    }
}
