package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.application.port.in.FavouritesUseCase;
import de.anashabib.lyricsync.learning.application.port.out.FavouriteStore;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class FavouritesService implements FavouritesUseCase {

    private final FavouriteStore favourites;
    private final LearnerStore learners;
    private final PublishedSongs songs;

    @Override
    public boolean add(UUID accountId, UUID songId) {
        if (songs.among(List.of(songId)).isEmpty()) {
            return false;
        }
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now)); // the news about the account can be slower than its first click
        favourites.add(accountId, songId, now);
        return true;
    }

    @Override
    public void remove(UUID accountId, UUID songId) {
        favourites.remove(accountId, songId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublishedSongs.Card> list(UUID accountId) {
        List<UUID> newestFirst = favourites.songsOf(accountId);
        Map<UUID, PublishedSongs.Card> cards = songs.cardsOf(newestFirst);
        return newestFirst.stream().map(cards::get).filter(Objects::nonNull).toList();
    }
}
