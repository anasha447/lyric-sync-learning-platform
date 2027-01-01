package de.anashabib.lyricsync.learning.adapter.in.job;

import de.anashabib.lyricsync.learning.application.port.in.DeleteLearnerUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class DeletedAccountsJob {

    private final DeleteLearnerUseCase learners;

    @Scheduled(initialDelayString = "PT20M", fixedDelayString = "PT24H")
    void forgetOld() {
        learners.forgetOldDeletions();
    }
}
