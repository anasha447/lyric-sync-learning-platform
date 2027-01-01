package de.anashabib.lyricsync.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Every song, also those learners can't see. So only for the admin area, and for what learners have heard themselves.
 * Part of the catalog module's public API.
 */
public interface AllSongs {

    List<Title> titles();

    /** The lines of a song by their id; empty if there is no such song. */
    Optional<Map<UUID, LineText>> linesOf(UUID songId);

    /** The words of these songs that still need an admin, as the songs write them. A song without any is missing. */
    Map<UUID, Set<String>> wordsWithoutMeaning(Collection<UUID> songIds);

    record Title(UUID id, String slug, String title, boolean published) {
    }

    /** @param translation null if there is none */
    record LineText(int index, String text, String translation) {
    }
}
