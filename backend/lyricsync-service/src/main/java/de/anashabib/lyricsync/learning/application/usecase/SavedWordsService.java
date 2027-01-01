package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.catalog.PublishedLines.Line;
import de.anashabib.lyricsync.catalog.PublishedLines.WordPlace;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.dictionary.WordMeanings.Word;
import de.anashabib.lyricsync.learning.application.port.in.SavedWordsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult.Outcome;
import de.anashabib.lyricsync.learning.application.port.in.dto.SavedWordDetails;
import de.anashabib.lyricsync.learning.application.port.in.dto.SavedWordDetails.HeardIn;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.SavedWordStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.SavedWord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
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
    public Page<SavedWordDetails> list(UUID accountId, int page) {
        return Page.of(details(savedWords.find(accountId, page * Page.SIZE, Page.SIZE)), page, savedWords.count(accountId));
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
        Map<UUID, Word> words = dictionary.of(saved.stream().map(SavedWord::entryId).toList());
        Map<UUID, Line> visible = lines.of(saved.stream().flatMap(word -> word.lineIds().stream()).distinct().toList());
        return saved.stream()
                .filter(word -> words.containsKey(word.entryId())) // imports never delete an entry, but a person could
                .map(word -> details(word, words.get(word.entryId()), visible))
                .toList();
    }

    private static SavedWordDetails details(SavedWord saved, Word word, Map<UUID, Line> visible) {
        Optional<Line> heard = saved.lineIds().stream().map(visible::get).filter(Objects::nonNull).findFirst();
        HeardIn heardIn = heard.map(line -> new HeardIn(line.songSlug(), line.songTitle(), line.text(), line.translation()))
                .orElse(null);
        return new SavedWordDetails(saved.id(), word.lemma(), word.partOfSpeech(), word.gender(),
                heard.map(line -> line.meaningsOf(saved.entryId(), word.meanings())).orElseGet(() -> PublishedLines.meaningsWithoutLine(word.meanings())),
                word.forms().plural(), word.forms().present(), word.forms().past(), word.forms().perfect(),
                saved.lineIds().size(), saved.savedAt(), heardIn);
    }
}
