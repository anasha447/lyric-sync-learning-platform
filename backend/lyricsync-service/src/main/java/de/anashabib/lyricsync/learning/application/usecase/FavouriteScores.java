package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.SongScores;
import de.anashabib.lyricsync.learning.application.port.out.FavouriteStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/** Lets the library sort by favourites without knowing who has which. */
@Service
@RequiredArgsConstructor
class FavouriteScores implements SongScores {

    private final FavouriteStore favourites;

    @Override
    public SongOrder order() {
        return SongOrder.MOST_FAVOURITED;
    }

    @Override
    public Map<UUID, Long> scores() {
        return favourites.countPerSong();
    }
}
