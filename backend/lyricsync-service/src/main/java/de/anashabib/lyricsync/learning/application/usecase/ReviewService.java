package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.learning.domain.model.enums.Exercise;
import de.anashabib.lyricsync.learning.domain.model.enums.Mistake;
import de.anashabib.lyricsync.learning.domain.model.enums.Recall;
import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongSuggestions;
import de.anashabib.lyricsync.learning.application.port.in.dto.SongsToHear;
import de.anashabib.lyricsync.learning.application.port.in.dto.SongsToHear.Again;
import de.anashabib.lyricsync.learning.application.port.in.dto.SongsToHear.Next;
import de.anashabib.lyricsync.learning.application.port.out.PlayedSongStore;
import java.util.Set;
import java.util.stream.Stream;
import de.anashabib.lyricsync.catalog.PublishedLines;
import de.anashabib.lyricsync.catalog.PublishedLines.Clip;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.dictionary.WordMeanings.Word;
import de.anashabib.lyricsync.learning.application.port.in.ReviewsUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews;
import de.anashabib.lyricsync.learning.application.port.in.dto.DueReviews.Card;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewCounts;
import de.anashabib.lyricsync.learning.application.port.in.dto.ReviewResult;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.ReviewCardStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.ReviewCard;
import de.anashabib.lyricsync.learning.domain.model.ReviewProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class ReviewService implements ReviewsUseCase {

    private final ReviewCardStore cards;
    private final LearnerStore learners;
    private final PublishedLines lines;
    private final WordMeanings dictionary;
    private final ReviewCards reviewCards;
    private final PlayedSongStore played;
    private final PublishedSongs songs;
    private final SongSuggestions suggestions;

    @Override
    public DueReviews due(UUID accountId, Exercise exercise, int limit) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        if (wantsNewWords(learners.get(accountId), now)) { // asked again behind the lock: two tabs can open at the same moment
            Learner learner = learners.getToChange(accountId);
            if (wantsNewWords(learner, now)) {
                reviewCards.pick(learner, reviewCards.missingToday(learner, now), now);
            }
        }
        return waiting(accountId, exercise, limit, now);
    }

    @Override
    public DueReviews more(UUID accountId, Exercise exercise, int limit) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        reviewCards.pickMore(learners.getToChange(accountId), exercise, now);
        return waiting(accountId, exercise, limit, now);
    }

    @Override
    public DueReviews again(UUID accountId, Exercise exercise, int limit) {
        List<UUID> round = due(accountId, exercise, limit).cards().stream().map(Card::id).toList();
        Instant now = Instant.now();
        reviewCards.exchange(learners.getToChange(accountId), exercise, round, now);
        return waiting(accountId, exercise, limit, now);
    }

    @Override
    public ReviewCounts count(UUID accountId) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        Learner learner = learners.get(accountId);
        int coming = reviewCards.comingToday(learner, now);
        return new ReviewCounts(coming - coming / 2 + visible(accountId, Exercise.CARD, now).cards().size(),
                coming / 2 + visible(accountId, Exercise.GAP, now).cards().size());
    }

    @Override
    public SongsToHear songs(UUID accountId) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        Learner learner = learners.get(accountId);
        List<PlayedSongStore.Waiting> waiting = played.waiting(accountId, learner.dayOf(now));
        Map<UUID, PublishedSongs.Card> visible = songs.cardsOf(waiting.stream().map(PlayedSongStore.Waiting::songId).toList());
        Again again = waiting.stream().filter(song -> visible.containsKey(song.songId())).findFirst()
                .map(song -> new Again(visible.get(song.songId()), song.words())).orElse(null);

        String level = learner.level() == null ? null : learner.level().name();
        Next next = suggestions.next(level, learners.completedSongs(accountId)).map(song -> new Next(song, false))
                .or(() -> suggestions.next(level, Set.of()).map(song -> new Next(song, true))).orElse(null);
        return new SongsToHear(again, next);
    }

    private boolean wantsNewWords(Learner learner, Instant now) {
        return reviewCards.hasMore(learner.accountId()) && reviewCards.missingToday(learner, now) > 0;
    }

    private record Visible(List<ReviewCard> cards, Map<UUID, Word> words, Map<UUID, Clip> clips) {
    }

    /** One question to the dictionary and one to the catalog, however many words there are. */
    private Visible visible(UUID accountId, Exercise exercise, Instant now) {
        List<ReviewCard> due = cards.findDue(accountId, exercise, learners.get(accountId).dayOf(now));
        Map<UUID, Word> words = dictionary.of(due.stream().map(ReviewCard::entryId).toList());
        Map<UUID, Clip> clips = lines.clips(due.stream().flatMap(card -> card.lineIds().stream()).distinct().toList());
        return new Visible(due.stream()
                .filter(card -> words.containsKey(card.entryId()) && card.lineIds().stream().anyMatch(clips::containsKey))
                .filter(card -> exercise != Exercise.GAP || !shownLine(card, clips).placesOf(card.entryId()).isEmpty()).toList(), words, clips);
    }

    private DueReviews waiting(UUID accountId, Exercise exercise, int limit, Instant now) {
        Visible found = visible(accountId, exercise, now);
        List<ReviewCard> visible = found.cards();
        LocalDate today = learners.get(accountId).dayOf(now);
        List<Card> session = Stream.of(visible.stream().filter(ReviewCard::wasMissed),
                        visible.stream().filter(card -> !card.wasMissed() && !card.isNew()),
                        visible.stream().filter(ReviewCard::isNew).limit(ReviewCards.NEW_A_DAY))
                .flatMap(group -> group).limit(limit)
                .sorted(Comparator.comparing(card -> place(card, exercise, today)))
                .map(card -> details(card, found.words().get(card.entryId()), found.clips())).toList();
        return new DueReviews(visible.size(), reviewCards.hasMore(accountId), reviewCards.hasAny(accountId), session);
    }

    /** A mixed order that is another one each day and in each exercise, and the same after a reload. */
    private static UUID place(ReviewCard card, Exercise exercise, LocalDate today) {
        return UUID.nameUUIDFromBytes((card.id() + exercise.name() + today).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Optional<ReviewResult> answer(UUID accountId, UUID cardId, Exercise exercise, Recall recall, Mistake mistake) {
        Instant now = Instant.now();
        LocalDate today = lockAndGetToday(accountId, now);
        return cards.find(accountId, cardId, exercise).map(card -> {
            ReviewProgress progress = card.progress();
            if (progress.isDue(today)) {
                progress = progress.answer(recall, today);
                cards.answer(card, exercise, recall, mistake, progress, today, now);
            }
            return new ReviewResult(progress.dueOn(), progress.learned());
        });
    }

    @Override
    public boolean undo(UUID accountId, UUID cardId, Exercise exercise) {
        return cards.undo(accountId, cardId, exercise, lockAndGetToday(accountId, Instant.now()));
    }

    @Override
    public boolean remove(UUID accountId, UUID cardId, Exercise exercise) {
        Instant now = Instant.now();
        lockAndGetToday(accountId, now);
        return cards.remove(accountId, cardId, exercise, now);
    }

    private LocalDate lockAndGetToday(UUID accountId, Instant now) {
        learners.add(Learner.create(accountId, now));
        return learners.getToChange(accountId).dayOf(now);
    }

    private static Clip shownLine(ReviewCard card, Map<UUID, Clip> clips) {
        return clips.get(card.lineFrom(card.lineIds().stream().filter(clips::containsKey).toList()));
    }

    private static Card details(ReviewCard card, Word word, Map<UUID, Clip> clips) {
        Clip clip = shownLine(card, clips);
        return new Card(card.id(), word.lemma(), word.partOfSpeech(), word.gender(),
                clip.line().meaningsOf(card.entryId(), word.meanings()),
                word.forms().plural(), word.forms().present(), word.forms().past(), word.forms().perfect(),
                card.saved(), card.progress().daysIfKnown(), PlayableLine.of(clip, card.entryId()));
    }
}
