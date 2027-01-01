package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.SongOrder;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.LibraryResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.PublicSongResponse;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static de.anashabib.lyricsync.catalog.adapter.in.web.SharedAnswer.checkPage;
import static de.anashabib.lyricsync.catalog.adapter.in.web.SharedAnswer.parseLevel;
import static de.anashabib.lyricsync.catalog.adapter.in.web.SharedAnswer.tagOf;

/** The public library: published songs only, the same answer for every learner, so caches may share it. */
@RestController
@RequestMapping("/api/songs")
public class SongController {

    private final BrowseSongsUseCase browse;
    private final String mediaBaseUrl;

    public SongController(BrowseSongsUseCase browse,
                          @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.browse = browse;
        this.mediaBaseUrl = mediaBaseUrl.replaceAll("/+$", "");
    }

    /** The newest first, unless something else is asked for. */
    @GetMapping
    public ResponseEntity<LibraryResponse> list(@RequestParam(required = false) String level,
                                                @RequestParam(required = false) String category,
                                                @RequestParam(defaultValue = "latest") String sort,
                                                @RequestParam(defaultValue = "0") int page) {
        checkPage(page);
        LibraryFilter filter;
        try {
            filter = new LibraryFilter(parseLevel(level), category == null ? null : new Slug(category), SongOrder.fromCode(sort));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
        return SharedAnswer.of(LibraryResponse.from(browse.listPublished(filter, page), browse.orders(), mediaBaseUrl));
    }

    // the version alone isn't enough: a dictionary import changes meanings, and a release can add a field,
    // without a new version of the song
    @GetMapping("/{slug}")
    public ResponseEntity<PublicSongResponse> get(@PathVariable String slug) {
        return Slug.parse(slug).flatMap(browse::findPublished)
                .map(published -> {
                    PublicSongResponse body = PublicSongResponse.from(published, mediaBaseUrl);
                    return SharedAnswer.of("v" + published.song().version() + "-" + tagOf(body), body);
                })
                .orElseThrow(() -> SharedAnswer.notFound("No published song '" + slug + "'"));
    }
}
