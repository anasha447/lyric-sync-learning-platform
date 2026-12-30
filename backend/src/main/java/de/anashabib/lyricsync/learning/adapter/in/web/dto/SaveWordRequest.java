package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Only the word in the song. The entry and the line follow from it, so nobody can make up a pair. */
public record SaveWordRequest(@NotNull UUID tokenId) {
}
