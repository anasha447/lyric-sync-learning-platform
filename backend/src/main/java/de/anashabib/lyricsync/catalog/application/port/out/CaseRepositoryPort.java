package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface CaseRepositoryPort {

    /** Removes the song's groups and stores these. The admin's decisions stay. */
    void replace(Song song, SongAnalysis analysis);

    /** By line index, in the order they are sung. */
    Map<Integer, List<StoredCase>> findBySong(UUID songId);

    /** The song a group belongs to. */
    Optional<UUID> songOf(UUID caseId);

    void decide(UUID caseId, CaseDecision decision);

    /** Accepts what the rules found, wherever nobody has decided yet. */
    void confirmOpen(UUID songId);

    /** @param decision null while nobody has decided */
    record StoredCase(UUID id, CaseGroup group, CaseDecision decision) {

        /** What learners see; null for nothing. */
        public GrammarCase confirmed() {
            return decision == null ? null : decision.wordCase();
        }

        /** Null if the admin chose another case: then the rule was wrong, and so is its text. */
        public String explanation() {
            boolean changed = decision != null && decision != CaseDecision.of(group.wordCase());
            return changed ? null : group.rule().explain(group.decidedBy(), group.wordCase());
        }
    }
}
