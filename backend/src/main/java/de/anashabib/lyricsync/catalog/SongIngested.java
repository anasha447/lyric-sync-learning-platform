package de.anashabib.lyricsync.catalog;

import org.springframework.modulith.events.Externalized;

import java.util.List;
import java.util.UUID;

/**
 * A song's lines are ready to be analysed. Sent to the nlp-service through RabbitMQ; the outbox keeps
 * it until RabbitMQ has accepted it. Instrumental lines have no words, so they aren't included.
 *
 * @param runId comes back in the answer, so an answer to an earlier request can't be taken for this one
 */
@Externalized("lyricsync::song.ingested")
public record SongIngested(UUID songId, UUID runId, List<Line> lines) {

    public record Line(int index, String text) {
    }
}
