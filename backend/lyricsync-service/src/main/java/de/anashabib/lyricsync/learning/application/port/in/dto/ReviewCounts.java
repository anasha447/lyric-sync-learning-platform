package de.anashabib.lyricsync.learning.application.port.in.dto;

/** How many words wait in each exercise, for the menu. */
public record ReviewCounts(int cards, int gaps) {
}
