package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.application.port.out.StartedSongStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class ContinueListeningService implements ContinueListeningUseCase {

    static final int MOST = 10;
    private static final Duration STAYS_AWAY = Duration.ofHours(24);

    private final StartedSongStore started;
    private final LearnerStore learners;
    private final PublishedSongs songs;
    private final ReviewCards reviewCards;

    @Override
    @Transactional(readOnly = true)
    public List<Started> list(UUID accountId) {
        List<StartedSong> newestFirst = started.of(accountId);
        Map<UUID, PublishedSongs.Card> cards = songs.cardsOf(newestFirst.stream().map(StartedSong::songId).toList());
        return newestFirst.stream().filter(song -> cards.containsKey(song.songId()))
                .map(song -> new Started(cards.get(song.songId()), song.positionMs(), song.playedAt())).toList();
    }

    @Override
    public boolean played(UUID accountId, UUID songId, int positionMs) {
        PublishedSongs.Card card = songs.cardsOf(List.of(songId)).get(songId);
        if (card == null) {
            return false;
        }
        if (positionMs < 0 || positionMs > card.durationMs()) {
            throw new IllegalArgumentException("positionMs must be between 0 and " + card.durationMs());
        }
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now)); // the news about the account can be slower than its first click
        Learner learner = learners.getToChange(accountId); // two devices at the same moment can't both add an eleventh song
        started.played(accountId, new StartedSong(songId, positionMs, now), now.minus(STAYS_AWAY));
        started.keepNewest(accountId, MOST);
        reviewCards.played(learner, songId, now); // also a completed song, or one removed from the list
        return true;
    }

    @Override
    public void remove(UUID accountId, UUID songId) {
        started.remove(accountId, songId, Instant.now());
    }

    @Override
    public void restore(UUID accountId, UUID songId) {
        started.restore(accountId, songId);
        started.keepNewest(accountId, MOST);
    }

    @Override
    public void forgetOldRemovals() {
        started.forgetRemovalsBefore(Instant.now().minus(STAYS_AWAY));
    }
}
