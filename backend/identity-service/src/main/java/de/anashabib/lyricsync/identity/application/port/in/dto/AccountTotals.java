package de.anashabib.lyricsync.identity.application.port.in.dto;

/** @param newThisMonth since the first day of the month in Berlin */
public record AccountTotals(long total, long newThisMonth) {
}
