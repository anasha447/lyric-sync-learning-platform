package de.anashabib.lyricsync.learning.application.port.in.dto;

import java.time.LocalDate;

/** @param dueOn null once the word is learned */
public record ReviewResult(LocalDate dueOn, boolean learned) {
}
