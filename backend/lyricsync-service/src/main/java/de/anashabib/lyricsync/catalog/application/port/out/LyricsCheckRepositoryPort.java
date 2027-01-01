package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.LyricsMark;
import de.anashabib.lyricsync.catalog.domain.model.enums.LyricsCheckState;
import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LyricsCheckRepositoryPort {

    /** @return false while another check of this song is under way */
    boolean start(UUID songId, UUID checkId, Instant now);

    /** WAITING to RUNNING. False if somebody else has taken it: a message can come twice. */
    boolean take(UUID checkId);

    /** From RUNNING to the end. False if the check was given up or replaced meanwhile. */
    boolean finish(UUID checkId, LyricsCheckState end);

    void giveUpStartedBefore(Instant limit);

    Optional<LyricsCheckState> stateOf(UUID songId);

    List<LyricsMark> marksOf(UUID songId);

    /** Decisions stay: what the admin ignored isn't shown again. */
    void replaceOpenMarks(UUID songId, List<LyricsMark> found);

    Optional<UUID> songOf(UUID markId);

    /** @param decision null to open it again */
    void decide(UUID markId, MarkDecision decision, String correction, boolean wholeLine);

    /** They are in the lyrics now. */
    void removeAccepted(UUID songId);
}
