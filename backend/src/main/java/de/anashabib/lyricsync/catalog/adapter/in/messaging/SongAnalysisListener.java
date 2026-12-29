package de.anashabib.lyricsync.catalog.adapter.in.messaging;

import de.anashabib.lyricsync.catalog.application.port.in.RecordAnalysisUseCase;
import de.anashabib.lyricsync.catalog.config.IngestionMessagingConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Takes in what the nlp-service found, and the songs it had to give up on. */
@Component
@RequiredArgsConstructor
class SongAnalysisListener {

    private final RecordAnalysisUseCase recordAnalysis;

    @RabbitListener(queues = IngestionMessagingConfig.SONG_ANALYZED)
    void analyzed(SongAnalyzedMessage message) {
        recordAnalysis.succeeded(message.toAnalysis());
    }

    @RabbitListener(queues = IngestionMessagingConfig.SONG_FAILED)
    void failed(FailedMessage message,
                @Header(name = IngestionMessagingConfig.FAILURE_REASON, required = false) String reason) {
        recordAnalysis.failed(message.songId(), message.runId(),
                reason == null ? "The word analysis stopped unexpectedly, several times in a row" : reason);
    }

    /** Every message in the pipeline names its song and run; a dead letter can be any of them. */
    record FailedMessage(UUID songId, UUID runId) {
    }
}
