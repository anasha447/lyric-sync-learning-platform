package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongWords;
import de.anashabib.lyricsync.catalog.application.port.in.dto.WordCorrection;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The admin checks what the analysis found, and what learners will read about each word. */
public interface CheckWordsUseCase {

    Optional<SongWords> words(UUID songId);

    List<EntryChoice> search(String spelling);

    /**
     * Decides about one word, or about the same word in the whole song. A new analysis keeps the decision.
     *
     * @return the song's words as they are now; empty if there is no such word
     * @throws IllegalStateException while the song is being analysed
     * @throws de.anashabib.lyricsync.catalog.domain.validation.SongRejectedException for an unknown entry, or meanings it doesn't have
     */
    Optional<SongWords> correct(UUID tokenId, WordCorrection correction);
}
