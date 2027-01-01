package de.anashabib.lyricsync.learning.application.port.in;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerDetails;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerPage;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerTotals;

import java.util.Optional;
import java.util.UUID;

/** Who learns here. Only for admins, and only for looking. */
public interface LearnerListUseCase {

    /**
     * The newest first.
     *
     * @param email a part of the address, or empty for everybody
     */
    LearnerPage page(String accessToken, String email, int page);

    Optional<LearnerDetails> find(String accessToken, UUID accountId);

    LearnerTotals totals(String accessToken);
}
