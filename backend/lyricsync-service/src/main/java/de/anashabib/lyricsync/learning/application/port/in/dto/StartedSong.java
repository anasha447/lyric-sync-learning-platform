package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.time.Instant;
import java.util.UUID;

/** @param positionMs where the person stopped */
public record StartedSong(UUID songId, int positionMs, Instant playedAt) {
}
