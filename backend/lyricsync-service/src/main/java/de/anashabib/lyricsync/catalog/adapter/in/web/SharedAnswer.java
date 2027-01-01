package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.application.usecase.LibraryCopies;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

/** What the public addresses have in common: the same answer for every visitor, so caches may share it. */
final class SharedAnswer {

    private static final CacheControl BROWSER = CacheControl.maxAge(LibraryCopies.IN_THE_BROWSER)
            .cachePublic()
            .staleWhileRevalidate(LibraryCopies.IN_THE_BROWSER_WHILE_ASKING);
    // only Cloudflare reads this header, and it doesn't pass it on
    private static final CacheControl CLOUDFLARE = CacheControl.maxAge(LibraryCopies.AT_CLOUDFLARE)
            .cachePublic()
            .staleIfError(LibraryCopies.AT_CLOUDFLARE_WHILE_WE_ARE_DOWN);

    private static final int MAX_PAGE = 1000; // 20,000 songs; the database reads and drops every song before a page

    private SharedAnswer() {
    }

    static <T> ResponseEntity<T> of(T body) {
        return of(tagOf(body), body);
    }

    // same tag, same JSON: Spring answers 304 itself when If-None-Match matches
    static <T> ResponseEntity<T> of(String etag, T body) {
        return ResponseEntity.ok()
                .eTag(etag)
                .cacheControl(BROWSER)
                .header("Cloudflare-CDN-Cache-Control", CLOUDFLARE.getHeaderValue())
                .header("Cache-Tag", LibraryCopies.TAG)
                .body(body);
    }

    static String tagOf(Object body) {
        return Integer.toHexString(body.hashCode());
    }

    static ErrorResponseException notFound(String detail) {
        var notFound = new ErrorResponseException(HttpStatus.NOT_FOUND,
                ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, detail), null);
        // without this, Cloudflare keeps a 404 for minutes, also after the song is published
        notFound.getHeaders().setCacheControl(CacheControl.noStore());
        return notFound;
    }

    static void checkPage(int page) {
        if (page < 0 || page > MAX_PAGE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be between 0 and " + MAX_PAGE);
        }
    }

    static CefrLevel parseLevel(String level) {
        if (level == null || level.isBlank()) {
            return null;
        }
        try {
            return CefrLevel.fromCode(level);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "level must be A1, A2, B1 or B2");
        }
    }
}
