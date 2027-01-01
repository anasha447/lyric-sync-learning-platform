package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.catalog.SongLibrary;
import de.anashabib.lyricsync.learning.application.port.in.ProgressUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Progress;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.UUID;

/** Apart from the songs on purpose: their answers are cached and the same for everybody. */
@RestController
@RequiredArgsConstructor
class ProgressController {

    private final ProgressUseCase progress;

    @GetMapping("/api/progress")
    Progress get(Principal account) {
        return progress.get(UUID.fromString(account.getName())); // the subject of the token
    }

    /** The library's filter "Not completed". Sorted and filtered like the library itself. */
    @GetMapping("/api/progress/songs/not-completed")
    SongLibrary.Page notCompleted(Principal account, @RequestParam(required = false) String level,
                                  @RequestParam(required = false) String category,
                                  @RequestParam(defaultValue = "latest") String sort,
                                  @RequestParam(defaultValue = "0") int page) {
        try {
            return progress.notCompleted(UUID.fromString(account.getName()), level, category, sort, page);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }
}
