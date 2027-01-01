package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.application.port.in.ProgressUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Progress;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
