package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.PublicSongResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongPageResponse;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.application.usecase.LibraryCopies;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


/** The public library: published songs only, the same answer for every learner, so caches may share it. */
@RestController
@RequestMapping("/api/songs")
public class SongController {

    private static final CacheControl BROWSER = CacheControl.maxAge(LibraryCopies.IN_THE_BROWSER)
            .cachePublic()
            .staleWhileRevalidate(LibraryCopies.IN_THE_BROWSER_WHILE_ASKING);
    // only Cloudflare reads this header, and it doesn't pass it on
    private static final CacheControl CLOUDFLARE = CacheControl.maxAge(LibraryCopies.AT_CLOUDFLARE)
            .cachePublic()
            .staleIfError(LibraryCopies.AT_CLOUDFLARE_WHILE_WE_ARE_DOWN);

    private static final int MAX_PAGE = 1000; // 20,000 songs; the database reads and drops every song before a page

    private final BrowseSongsUseCase browse;
    private final String mediaBaseUrl;

    public SongController(BrowseSongsUseCase browse,
                          @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.browse = browse;
        this.mediaBaseUrl = mediaBaseUrl.replaceAll("/+$", "");
    }

    @GetMapping
    public ResponseEntity<SongPageResponse> list(@RequestParam(required = false) String level,
                                                 @RequestParam(defaultValue = "0") int page) {
        if (page < 0 || page > MAX_PAGE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be between 0 and " + MAX_PAGE);
        }
        SongPageResponse body = SongPageResponse.from(browse.listPublished(parseLevel(level), page), mediaBaseUrl);
        return shared(tagOf(body), body);
    }

    // the version alone isn't enough: a dictionary import changes meanings, and a release can add a field,
    // without a new version of the song
    @GetMapping("/{slug}")
    public ResponseEntity<PublicSongResponse> get(@PathVariable String slug) {
        return browse.findPublished(parseSlug(slug))
                .map(published -> {
                    PublicSongResponse body = PublicSongResponse.from(published, mediaBaseUrl);
                    return shared("v" + published.song().version() + "-" + tagOf(body), body);
                })
                .orElseThrow(() -> notFound(slug));
    }

    // same tag, same JSON: Spring answers 304 itself when If-None-Match matches
    private static <T> ResponseEntity<T> shared(String etag, T body) {
        return ResponseEntity.ok()
                .eTag(etag)
                .cacheControl(BROWSER)
                .header("Cloudflare-CDN-Cache-Control", CLOUDFLARE.getHeaderValue())
                .header("Cache-Tag", LibraryCopies.TAG)
                .body(body);
    }

    private static String tagOf(Object body) {
        return Integer.toHexString(body.hashCode());
    }

    private static CefrLevel parseLevel(String level) {
        if (level == null || level.isBlank()) {
            return null;
        }
        try {
            return CefrLevel.fromCode(level);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "level must be A1, A2, B1 or B2");
        }
    }

    // a value that can't be a slug can't be a song either: 404, not a validation error
    private static Slug parseSlug(String slug) {
        try {
            return new Slug(slug);
        } catch (IllegalArgumentException e) {
            throw notFound(slug);
        }
    }

    private static ErrorResponseException notFound(String slug) {
        var notFound = new ErrorResponseException(HttpStatus.NOT_FOUND,
                ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No published song '" + slug + "'"), null);
        // without this, Cloudflare keeps a 404 for minutes, also after the song is published
        notFound.getHeaders().setCacheControl(CacheControl.noStore());
        return notFound;
    }
}
