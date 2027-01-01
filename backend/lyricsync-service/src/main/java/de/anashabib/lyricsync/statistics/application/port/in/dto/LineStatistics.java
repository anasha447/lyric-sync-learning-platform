package de.anashabib.lyricsync.statistics.application.port.in.dto;

import java.util.UUID;

/** @param translation null if there is none */
public record LineStatistics(UUID id, int index, String text, String translation, long replays) {
}
