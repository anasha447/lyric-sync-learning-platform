package de.anashabib.lyricsync;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;

/**
 * Sends waiting messages again. Events for RabbitMQ are first stored in events.event_publication; if
 * RabbitMQ is down they stay there, and without this they would wait until the next restart.
 */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
class OutboxConfig {

    private final IncompleteEventPublications waiting;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    void sendAgain() {
        waiting.resubmitIncompletePublicationsOlderThan(Duration.ofMinutes(1));
    }
}
