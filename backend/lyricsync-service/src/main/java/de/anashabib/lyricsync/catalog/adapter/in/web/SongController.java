package de.anashabib.lyricsync.catalog.adapter.in.web;

import de.anashabib.lyricsync.catalog.adapter.in.web.dto.PublicSongResponse;
import de.anashabib.lyricsync.catalog.adapter.in.web.dto.SongPageResponse;
import de.anashabib.lyricsync.catalog.application.port.in.BrowseSongsUseCase;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @GetMapping
    public ResponseEntity<SongPageResponse> list(@RequestParam(required = false) String level,
                                                 @RequestParam(defaultValue = "0") int page) {
        checkPage(page);
        return SharedAnswer.of(SongPageResponse.from(browse.listPublished(parseLevel(level), page), mediaBaseUrl));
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
