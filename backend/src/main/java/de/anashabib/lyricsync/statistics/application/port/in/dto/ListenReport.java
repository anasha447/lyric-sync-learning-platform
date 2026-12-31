package de.anashabib.lyricsync.statistics.application.port.in.dto;

import java.util.Map;
import java.util.UUID;

/**
 * What a browser saw during one listen.
 *
 * @param listened enough was played to count; words can be looked up in less time too
 * @param finished the listen reached the end of the song
 * @param lookups  how often the card of a word was opened, by token
 * @param replays  how often a line was played again, by line
 */
public record ListenReport(UUID songId, boolean listened, boolean finished, Map<UUID, Integer> lookups, Map<UUID, Integer> replays) {
}
