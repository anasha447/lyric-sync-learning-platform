package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

/** @param known true for "I know it", false for "Not yet" */
public record AnswerRequest(@NotNull Boolean known) {
}
