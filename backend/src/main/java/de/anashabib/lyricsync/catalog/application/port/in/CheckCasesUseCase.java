package de.anashabib.lyricsync.catalog.application.port.in;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCases;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;

import java.util.Optional;
import java.util.UUID;

/** The admin confirms Akkusativ and Dativ. Learners see only what is confirmed. */
public interface CheckCasesUseCase {

    Optional<SongCases> cases(UUID songId);

    /**
     * A new analysis keeps the decision.
     *
     * @return the song's cases as they are now; empty if there is no such group
     * @throws IllegalStateException while the song is being analysed
     */
    Optional<SongCases> decide(UUID caseId, CaseDecision decision);

    /**
     * Accepts everything nobody has decided about yet and where the AI agrees with the rule.
     *
     * @param unchecked also what the AI gave no answer about
     * @throws IllegalStateException while the song is being analysed
     */
    Optional<SongCases> confirmAll(UUID songId, boolean unchecked);
}
