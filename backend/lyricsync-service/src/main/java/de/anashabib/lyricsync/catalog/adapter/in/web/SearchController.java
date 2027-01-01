package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SearchResponse;
import de.anashabib.lyricsync.catalog.application.port.in.SearchSongsUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Apart from /api/songs/{slug}, where a song called "Search" has its address. */
@RestController
public class SearchController {

    private static final int MAX_LENGTH = 80;

    private final SearchSongsUseCase search;
    private final String mediaBaseUrl;

    public SearchController(SearchSongsUseCase search, @Value("${app.storage.public-base-url}") String mediaBaseUrl) {
        this.search = search;
        this.mediaBaseUrl = mediaBaseUrl.replaceAll("/+$", "");
    }

    @GetMapping("/api/search")
    public ResponseEntity<SearchResponse> search(@RequestParam String q, @RequestParam(required = false) String level,
                                                 @RequestParam(defaultValue = "0") int page) {
        String text = q.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q must have 1 to " + MAX_LENGTH + " characters");
        }
        SharedAnswer.checkPage(page);
        return SharedAnswer.of(SearchResponse.from(search.search(text, SharedAnswer.parseLevel(level), page), mediaBaseUrl));
    }
}
