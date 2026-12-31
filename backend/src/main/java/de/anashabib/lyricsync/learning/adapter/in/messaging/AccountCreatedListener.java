package de.anashabib.lyricsync.learning.adapter.in.messaging;

import de.anashabib.lyricsync.learning.application.port.in.LearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.in.exception.AccountDeletedException;
import de.anashabib.lyricsync.learning.config.LearningMessagingConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Only a backend with a web server listens; the dictionary import has other work to do. */
@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class AccountCreatedListener {

    private final LearnerUseCase learners;

    /** As the identity-service sends it; the message says more, but a learner needs only the id. */
    record AccountCreated(UUID accountId) {
    }

    @RabbitListener(queues = LearningMessagingConfig.ACCOUNT_CREATED)
    void created(AccountCreated message) {
        try {
            learners.create(message.accountId());
        } catch (AccountDeletedException e) {
            // it was deleted before this news arrived, so there is nothing left to do
        }
    }
}
