package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.catalog.PublishedLines.Clip;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.dictionary.WordMeanings.Word;
import de.anashabib.lyricsync.learning.application.port.in.ReviewsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Card;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Line;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Place;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewResult;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.ReviewCard;
import de.anashabib.lyricsync.learning.domain.model.ReviewProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static de.anashabib.lyricsync.learning.application.usecase.ReviewCards.today;

@Service
@RequiredArgsConstructor
@Transactional
class ReviewService implements ReviewsUseCase {

    private final ReviewCardStore cards;
    private final LearnerStore learners;
    private final PublishedLines lines;
    private final WordMeanings dictionary;

    /** One question to the dictionary and one to the catalog, however many words there are. */
    @Override
    public DueReviews due(UUID accountId, int limit) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        List<ReviewCard> due = cards.findDue(accountId, today(learners.get(accountId), now));
        Map<UUID, Word> words = dictionary.of(due.stream().map(ReviewCard::entryId).toList());
        Map<UUID, Clip> clips = lines.clips(due.stream().flatMap(card -> card.lineIds().stream()).distinct().toList());
        List<Card> shown = due.stream()
                .filter(card -> words.containsKey(card.entryId()) && card.lineIds().stream().anyMatch(clips::containsKey))
                .map(card -> details(card, words.get(card.entryId()), clips))
                .toList();
        return new DueReviews(shown.size(), shown.stream().limit(limit).toList());
    }

    @Override
    public Optional<ReviewResult> answer(UUID accountId, UUID cardId, boolean known) {
        Instant now = Instant.now();
        LocalDate today = lockAndGetToday(accountId, now);
        return cards.find(accountId, cardId).map(card -> {
            ReviewProgress progress = card.progress();
            if (progress.isDue(today)) {
                progress = progress.answer(known, today);
                cards.answer(card, known, progress, today, now);
            }
            return new ReviewResult(progress.dueOn(), progress.learned());
        });
    }

    @Override
    public boolean undo(UUID accountId, UUID cardId) {
        return cards.undo(accountId, cardId, lockAndGetToday(accountId, Instant.now()));
    }

    @Override
    public boolean remove(UUID accountId, UUID cardId) {
        Instant now = Instant.now();
        lockAndGetToday(accountId, now);
        return cards.remove(accountId, cardId, now);
    }

    private LocalDate lockAndGetToday(UUID accountId, Instant now) {
        learners.add(Learner.create(accountId, now));
        return today(learners.getToChange(accountId), now);
    }

    private static Card details(ReviewCard card, Word word, Map<UUID, Clip> clips) {
        Clip clip = clips.get(card.lineFrom(card.lineIds().stream().filter(clips::containsKey).toList()));
        List<Place> places = clip.words().stream().filter(place -> place.entryId().equals(card.entryId()))
                .map(place -> new Place(place.start(), place.end())).toList();
        return new Card(card.id(), word.lemma(), word.partOfSpeech(), word.gender(), word.meanings(),
                word.forms().plural(), word.forms().present(), word.forms().past(), word.forms().perfect(),
                card.saved(), card.progress().daysIfKnown(),
                new Line(clip.line().songSlug(), clip.line().songTitle(), clip.line().text(), clip.line().translation(),
                        clip.audioUrl(), clip.startMs(), clip.endMs(), places));
    }
}
