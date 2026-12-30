package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lines of songs in the library, and the words in them. Part of the catalog module's public API. */
public interface PublishedLines {

    /** Where this word stands; empty if there is no such word in the library. */
    Optional<WordPlace> placeOf(UUID tokenId);

    /** The lines with these ids, all in one query. A line that learners can't see is missing from the map. */
    Map<UUID, Line> of(Collection<UUID> lineIds);

    /** @param entryId the word's dictionary entry, or null if the dictionary doesn't have it */
    record WordPlace(UUID songId, UUID lineId, UUID entryId) {
    }

    /** @param translation null if there is none */
    record Line(String songSlug, String songTitle, String text, String translation) {
    }
}
