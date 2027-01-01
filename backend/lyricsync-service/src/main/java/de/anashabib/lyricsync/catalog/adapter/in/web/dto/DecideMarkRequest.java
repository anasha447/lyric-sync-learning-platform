package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param correction what is really sung, one of the suggestions or typed; only for ACCEPTED
 * @param wholeLine  the correction is the whole line, not only the wrong words
 */
public record DecideMarkRequest(@NotNull MarkDecision decision,
                                @Size(max = 500) @Pattern(regexp = "\\P{Cntrl}*", message = "must be one line") String correction,
                                Boolean wholeLine) {

    @AssertTrue(message = "ACCEPTED needs a correction, IGNORED has none")
    boolean isComplete() {
        return decision == null || (decision == MarkDecision.ACCEPTED) == (correction != null && !correction.isBlank());
    }
}
