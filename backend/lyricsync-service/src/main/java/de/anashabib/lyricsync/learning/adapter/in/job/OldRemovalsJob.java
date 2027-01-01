package de.anashabib.lyricsync.learning.adapter.in.job;

import de.anashabib.lyricsync.learning.application.port.in.ContinueListeningUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class OldRemovalsJob {

    private final ContinueListeningUseCase continueListening;

    @Scheduled(initialDelayString = "PT25M", fixedDelayString = "PT24H")
    void forgetOld() {
        continueListening.forgetOldRemovals();
    }
}
