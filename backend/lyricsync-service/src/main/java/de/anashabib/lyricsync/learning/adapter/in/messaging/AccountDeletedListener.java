package de.anashabib.lyricsync.learning.adapter.in.messaging;

import de.anashabib.lyricsync.learning.application.port.in.DeleteLearnerUseCase;
import de.anashabib.lyricsync.learning.config.LearningMessagingConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class AccountDeletedListener {

    private final DeleteLearnerUseCase learners;

    /** As the identity-service sends it. */
    record AccountDeleted(UUID accountId) {
    }

    @RabbitListener(queues = LearningMessagingConfig.ACCOUNT_DELETED)
    void deleted(AccountDeleted message) {
        learners.delete(message.accountId());
    }
}
