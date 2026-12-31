package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.SongCompleted;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.out.ActivityStore;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.domain.model.InvalidLearnerException;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.LearnerChange;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class LearnerService implements LearnerUseCase {

    private static final int MAX_GUEST_COMPLETIONS = 1000;
    private static final int GUEST_SONGS_TO_REVIEW = 10; // more would bury a new learner in cards

    private final LearnerStore learners;
    private final ActivityStore activity;
    private final PublishedSongs songs;
    private final ReviewCards reviewCards;
    private final ApplicationEventPublisher events;

    @Override
    public void create(UUID accountId) {
        learners.add(Learner.create(accountId, Instant.now()));
    }

    @Override
    public Learner get(UUID accountId) {
        create(accountId);
        return learners.get(accountId);
    }

    @Override
    public Learner change(UUID accountId, LearnerChange change) {
        create(accountId);
        Learner changed = learners.getToChange(accountId).with(change);
        learners.save(changed);
        return changed;
    }

    @Override
    public Learner importGuest(UUID accountId, LearnerChange answers, Collection<UUID> completedSongs) {
        if (completedSongs.size() > MAX_GUEST_COMPLETIONS) {
            throw new InvalidLearnerException("completedSongs", "must be " + MAX_GUEST_COMPLETIONS + " at most");
        }
        create(accountId);
        Learner learner = learners.getToChange(accountId);
        if (learner.guestImportedAt() != null) {
            return learner;
        }
        Instant now = Instant.now();
        Learner merged = learner.withGuestAnswers(answers, now);
        learners.save(merged);
        var published = songs.among(completedSongs);
        addCompletions(accountId, published, now);
        published.stream().limit(GUEST_SONGS_TO_REVIEW).forEach(song -> reviewCards.finished(merged, song, now));
        return merged;
    }

    @Override
    public boolean completeSong(UUID accountId, UUID songId) {
        if (songs.among(Set.of(songId)).isEmpty()) {
            return false;
        }
        create(accountId);
        Instant now = Instant.now();
        addCompletions(accountId, Set.of(songId), now);
        Learner learner = learners.getToChange(accountId);
        activity.addSongDay(accountId, learner.dayOf(now)); // every time, also for a song they know already
        reviewCards.finished(learner, songId, now);
        return true;
    }

    private void addCompletions(UUID accountId, Collection<UUID> songIds, Instant now) {
        learners.addCompletions(accountId, songIds, now).forEach(song -> events.publishEvent(new SongCompleted(accountId, song)));
    }
}
