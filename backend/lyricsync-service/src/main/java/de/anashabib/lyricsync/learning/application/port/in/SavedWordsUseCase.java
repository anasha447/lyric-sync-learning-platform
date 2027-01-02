package de.anashabib.lyricsync.learning.application.port.in;
import de.anashabib.lyricsync.learning.application.port.in.dto.Page;
import de.anashabib.lyricsync.learning.application.port.in.dto.SaveResult;
import de.anashabib.lyricsync.learning.application.port.in.dto.SavedWordDetails;
import de.anashabib.lyricsync.learning.domain.model.WordSearch;

import java.util.UUID;

/** One's own saved words. Somebody else's look as if they didn't exist. */
public interface SavedWordsUseCase {

    /**
     * Saves the word a learner looked up. A word that is already saved gets this line as another sighting.
     *
     * @param tokenId the word as it stands in the song
     */
    SaveResult save(UUID accountId, UUID tokenId);

    Page<SavedWordDetails> list(UUID accountId, WordSearch search, int page);

    /** @return false if the learner has no such word */
    boolean remove(UUID accountId, UUID savedWordId);
}
