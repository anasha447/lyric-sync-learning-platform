package de.anashabib.lyricsync.identity.config;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.springframework.amqp.core.BindingBuilder.bind;

/**
 * <pre>
 * account.created ──► learning.account-created ──► the backend creates the learner
 * account.deleted ──► learning.account-deleted ──► the backend deletes the learner
 * </pre>
 * RabbitMQ throws a message away if no queue wants it. So the queues are created here, before the first account,
 * and not only by the backend, which may start later.
 */
@Configuration
@EnableScheduling
@EnableAsync
class MessagingConfig {

    @Bean
    Declarables accountQueues() {
        TopicExchange exchange = ExchangeBuilder.topicExchange("lyricsync").build(); // the same one as the backend's
        Queue created = QueueBuilder.durable("learning.account-created").quorum().build();
        Queue deleted = QueueBuilder.durable("learning.account-deleted").quorum().build();
        return new Declarables(exchange, created, bind(created).to(exchange).with("account.created"),
                deleted, bind(deleted).to(exchange).with("account.deleted"));
    }

    @Bean
    JacksonJsonMessageConverter messageConverter(JsonMapper json) {
        return new JacksonJsonMessageConverter(json);
    }

    /** Sends waiting messages again. They stay in the outbox while RabbitMQ is down. */
    @Bean
    OutboxRetry outboxRetry(IncompleteEventPublications waiting) {
        return new OutboxRetry(waiting);
    }

    record OutboxRetry(IncompleteEventPublications waiting) {

        @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
        void sendAgain() {
            waiting.resubmitIncompletePublicationsOlderThan(Duration.ofMinutes(1));
        }
    }
}
