package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.SongCompleted;
import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;
import de.anashabib.lyricsync.learning.application.port.out.ActivityStore;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.StartedSongStore;
import de.anashabib.lyricsync.learning.domain.model.InvalidLearnerException;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import de.anashabib.lyricsync.learning.domain.model.LearnerChange;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class LearnerService implements LearnerUseCase {

    private static final int MAX_GUEST_COMPLETIONS = 1000;
    private static final int GUEST_SONGS_TO_REVIEW = 10; // five words a day, so more would never be seen

    private final LearnerStore learners;
    private final ActivityStore activity;
    private final PublishedSongs songs;
    private final ReviewCards reviewCards;
    private final StartedSongStore started;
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
    public Learner importGuest(UUID accountId, LearnerChange answers, Collection<UUID> completedSongs, Collection<StartedSong> startedSongs) {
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
        learners.addCompletions(accountId, published, now).forEach(song -> events.publishEvent(new SongCompleted(accountId, song)));
        published.stream().limit(GUEST_SONGS_TO_REVIEW).forEach(song -> reviewCards.played(merged, song, now));
        takeOverStarted(merged, startedSongs, now);
        return merged;
    }

    @Override
    public boolean completeSong(UUID accountId, UUID songId) {
        if (songs.among(Set.of(songId)).isEmpty()) {
            return false;
        }
        create(accountId);
        Instant now = Instant.now();
        if (learners.finishSong(accountId, songId, now)) {
            events.publishEvent(new SongCompleted(accountId, songId));
        }
        Learner learner = learners.getToChange(accountId);
        activity.addSongDay(accountId, learner.dayOf(now)); // every time, also for a song they know already
        reviewCards.played(learner, songId, now);
        started.completed(accountId, songId);
        return true;
    }

    /** The browser can send anything: only real songs, a place inside the song, and no time in the future. */
    private void takeOverStarted(Learner learner, Collection<StartedSong> fromGuest, Instant now) {
        List<StartedSong> newest = fromGuest.stream().sorted(Comparator.comparing(StartedSong::playedAt).reversed())
                .limit(ContinueListeningService.MOST).toList();
        Map<UUID, PublishedSongs.Card> cards = songs.cardsOf(newest.stream().map(StartedSong::songId).distinct().toList());
        cards.keySet().forEach(song -> reviewCards.played(learner, song, now));
        started.addMissing(learner.accountId(), newest.stream().filter(song -> cards.containsKey(song.songId()))
                .map(song -> new StartedSong(song.songId(), Math.clamp(song.positionMs(), 0, cards.get(song.songId()).durationMs()),
                        song.playedAt().isAfter(now) ? now : song.playedAt())).toList());
        started.keepNewest(learner.accountId(), ContinueListeningService.MOST);
    }
}
