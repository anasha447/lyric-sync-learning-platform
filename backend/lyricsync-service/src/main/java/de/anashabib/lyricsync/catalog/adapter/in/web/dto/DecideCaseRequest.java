package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import jakarta.validation.constraints.NotNull;

public record DecideCaseRequest(@NotNull(message = "is missing") CaseDecision decision) {
}
