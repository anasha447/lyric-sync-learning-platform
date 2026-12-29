package de.anashabib.lyricsync.catalog.adapter.in.messaging;

import de.anashabib.lyricsync.catalog.MeaningsChanged;
import de.anashabib.lyricsync.catalog.config.IngestionMessagingConfig;
import de.anashabib.lyricsync.dictionary.DictionaryImported;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The import runs as its own process and can't reach the memory of the running backend, so the news comes
 * through RabbitMQ. Only a backend with a web server listens: the import must not take its own message.
 */
@Component
@ConditionalOnWebApplication
@RequiredArgsConstructor
class DictionaryImportListener {

    private final ApplicationEventPublisher events;

    /** The transaction puts the change into the outbox before RabbitMQ forgets the message. */
    @Transactional
    @RabbitListener(queues = IngestionMessagingConfig.DICTIONARY_IMPORTED)
    public void imported(DictionaryImported message) {
        events.publishEvent(new MeaningsChanged());
    }
}
