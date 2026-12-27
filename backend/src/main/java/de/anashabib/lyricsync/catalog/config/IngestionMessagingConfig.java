package de.anashabib.lyricsync.catalog.config;

import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.springframework.amqp.core.BindingBuilder.bind;

/**
 * The queues between the backend and the nlp-service. The backend creates all of them; the nlp-service
 * only uses what is there, so the two can't disagree.
 * <pre>
 * song.ingested ──► nlp.song-ingested ──► nlp-service ──► song.analyzed ──► catalog.song-analyzed
 *                          │ fails                                                │ fails
 *                          └────────────► lyricsync.dead ◄────────────────────────┘
 *                                           ├─► ingestion.dead-letters   (kept 14 days, to look into)
 *                                           └─► catalog.song-failed      (marks the song FAILED)
 * </pre>
 */
@Configuration
public class IngestionMessagingConfig {

    public static final String EXCHANGE = "lyricsync";
    public static final String DEAD_EXCHANGE = "lyricsync.dead";
    public static final String SONG_INGESTED = "nlp.song-ingested";
    public static final String SONG_ANALYZED = "catalog.song-analyzed";
    public static final String SONG_FAILED = "catalog.song-failed";
    public static final String DEAD_LETTERS = "ingestion.dead-letters";
    /** Set by whoever gives up on a message. Without it, RabbitMQ gave up because the consumer kept dying. */
    public static final String FAILURE_REASON = "x-failure-reason";

    private static final int MAX_CRASHES = 3;

    @Bean
    Declarables ingestionQueues() {
        TopicExchange exchange = ExchangeBuilder.topicExchange(EXCHANGE).build();
        FanoutExchange dead = ExchangeBuilder.fanoutExchange(DEAD_EXCHANGE).build();
        // a quorum queue counts deliveries, so a song that kills the consumer isn't tried forever
        Queue ingested = QueueBuilder.durable(SONG_INGESTED).quorum().deliveryLimit(MAX_CRASHES)
                .deadLetterExchange(DEAD_EXCHANGE).build();
        Queue analyzed = QueueBuilder.durable(SONG_ANALYZED).quorum().deliveryLimit(MAX_CRASHES)
                .deadLetterExchange(DEAD_EXCHANGE).build();
        Queue failed = QueueBuilder.durable(SONG_FAILED).build();
        Queue deadLetters = QueueBuilder.durable(DEAD_LETTERS).ttl((int) Duration.ofDays(14).toMillis()).build();
        return new Declarables(exchange, dead, ingested, analyzed, failed, deadLetters,
                bind(ingested).to(exchange).with("song.ingested"),
                bind(analyzed).to(exchange).with("song.analyzed"),
                bind(failed).to(dead),
                bind(deadLetters).to(dead));
    }

    @Bean
    JacksonJsonMessageConverter messageConverter(JsonMapper json) {
        return new JacksonJsonMessageConverter(json);
    }

    /** After the last retry: hand the message on together with the reason, instead of losing it. */
    @Bean
    MessageRecoverer deadLetterWithReason(AmqpTemplate rabbit) {
        return (message, cause) -> {
            var properties = message.getMessageProperties();
            if (SONG_FAILED.equals(properties.getConsumerQueue())) {
                return; // already a dead letter, and still kept in ingestion.dead-letters
            }
            Throwable root = cause;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            // our own checks say what's wrong; anything else is internal and belongs in the log
            properties.setHeader(FAILURE_REASON, root instanceof IllegalArgumentException
                    ? "The word analysis doesn't fit the song: " + root.getMessage()
                    : "The words could not be stored");
            rabbit.send(DEAD_EXCHANGE, properties.getReceivedRoutingKey(), message);
        };
    }
}
