package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.application.port.in.dto.WordCorrection;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Either the entry, or withoutEntry for a word that needs no meaning. Boolean, because a boolean could not be left out. */
public record CorrectWordRequest(
        UUID entryId,
        @Size(max = 10, message = "has more than 10 meanings") List<String> meanings,
        Boolean withoutEntry,
        Boolean wholeSong
) {
    @AssertTrue(message = "is required, or set withoutEntry")
    public boolean isEntryIdOrWithoutEntry() {
        return (entryId == null) == Boolean.TRUE.equals(withoutEntry);
    }

    public WordCorrection toCorrection() {
        return new WordCorrection(entryId, meanings, Boolean.TRUE.equals(wholeSong));
    }
}
