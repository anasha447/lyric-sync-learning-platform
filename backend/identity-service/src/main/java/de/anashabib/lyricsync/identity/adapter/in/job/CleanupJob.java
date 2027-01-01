package de.anashabib.lyricsync.identity.adapter.in.job;

import de.anashabib.lyricsync.identity.application.port.out.EmailTokenStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginAttemptStore;
import de.anashabib.lyricsync.identity.application.port.out.LoginStore;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** We keep nothing about logins for longer than we need it. */
@Component
@RequiredArgsConstructor
class CleanupJob {

    private final LoginStore logins;
    private final LoginAttemptStore attempts;
    private final EmailTokenStore emailTokens;
    private final Clock clock;

    @Scheduled(initialDelayString = "PT10M", fixedDelayString = "PT6H")
    void deleteOld() {
        logins.deleteOld(clock.instant());
        attempts.deleteOld(clock.instant());
        emailTokens.deleteOld(clock.instant());
    }
}
