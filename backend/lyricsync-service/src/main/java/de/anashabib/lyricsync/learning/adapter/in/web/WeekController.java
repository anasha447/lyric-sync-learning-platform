package de.anashabib.lyricsync.learning.adapter.in.web;

import de.anashabib.lyricsync.learning.application.port.in.WeekUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Week;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class WeekController {

    private final WeekUseCase week;

    @GetMapping("/api/me/week")
    Week get(Principal account) {
        return week.get(UUID.fromString(account.getName())); // the subject of the token
    }
}
