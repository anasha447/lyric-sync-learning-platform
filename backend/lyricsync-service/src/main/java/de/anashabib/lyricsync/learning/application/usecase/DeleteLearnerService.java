package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.learning.application.port.in.DeleteLearnerUseCase;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class DeleteLearnerService implements DeleteLearnerUseCase {

    /** Far longer than a login token (15 minutes) or a message that waits for RabbitMQ. */
    private static final Duration REMEMBER = Duration.ofDays(30);

    private final LearnerStore learners;

    @Override
    public void delete(UUID accountId) {
        learners.delete(accountId, Instant.now());
    }

    @Override
    public void forgetOldDeletions() {
        learners.forgetDeletionsBefore(Instant.now().minus(REMEMBER));
    }
}
