package de.anashabib.lyricsync.learning.config;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <pre>identity-service ──► account.created ──► learning.account-created ──► the learner</pre>
 * The identity-service creates the same queue, so the two must agree. Whoever starts first does it.
 */
@Configuration
public class LearningMessagingConfig {

    public static final String ACCOUNT_CREATED = "learning.account-created";

    @Bean
    Declarables learningQueues() {
        TopicExchange exchange = ExchangeBuilder.topicExchange("lyricsync").build();
        Queue created = QueueBuilder.durable(ACCOUNT_CREATED).quorum().build();
        return new Declarables(exchange, created, BindingBuilder.bind(created).to(exchange).with("account.created"));
    }
}
