package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.learning.application.port.in.FavouritesUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

/** Apart from the songs on purpose: their answers are cached and the same for everybody. */
@RestController
@RequestMapping("/api/favourites")
@RequiredArgsConstructor
class FavouriteController {

    private final FavouritesUseCase favourites;

    @GetMapping
    List<PublishedSongs.Card> list(Principal account) {
        return favourites.list(idOf(account));
    }

    @PutMapping("/{songId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void add(Principal account, @PathVariable UUID songId) {
        if (!favourites.add(idOf(account), songId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This song isn't in the library any more.");
        }
    }

    @DeleteMapping("/{songId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal account, @PathVariable UUID songId) {
        favourites.remove(idOf(account), songId);
    }

    private static UUID idOf(Principal account) {
        return UUID.fromString(account.getName()); // the subject of the token
    }
}
