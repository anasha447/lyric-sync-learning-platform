package de.anashabib.lyricsync.statistics.adapter.in.job;

import de.anashabib.lyricsync.statistics.application.port.in.CountSearchUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class OldSearchesJob {

    private final CountSearchUseCase searches;

    @Scheduled(initialDelayString = "PT30M", fixedDelayString = "PT24H")
    void forgetOld() {
        searches.forgetOld();
    }
}
