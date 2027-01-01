package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.application.port.in.FavouritesUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;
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
import java.util.Set;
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
    public Page<PublishedSongs.Card> list(UUID accountId, int page) {
        List<UUID> newestFirst = favourites.songsOf(accountId);
        Set<UUID> online = songs.among(newestFirst); // before cutting, so an offline song leaves no gap in a page
        List<UUID> shown = newestFirst.stream().filter(online::contains).toList();
        List<UUID> part = shown.stream().skip((long) page * Page.SIZE).limit(Page.SIZE).toList();
        Map<UUID, PublishedSongs.Card> cards = songs.cardsOf(part);
        return Page.of(part.stream().map(cards::get).filter(Objects::nonNull).toList(), page, shown.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> ids(UUID accountId) {
        return favourites.songsOf(accountId);
    }
}
