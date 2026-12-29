package de.anashabib.lyricsync.dictionary;

import org.springframework.modulith.events.Externalized;

/**
 * The imported words were replaced. Sent through RabbitMQ, because the import runs as its own process.
 * Part of the dictionary module's public API.
 */
@Externalized("lyricsync::dictionary.imported")
public record DictionaryImported(long entries, long forms) {
}
