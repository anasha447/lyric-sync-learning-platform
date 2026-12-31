package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;

import java.util.List;
import java.util.UUID;

/**
 * All groups of words with a proven case, for checking them. Lines without one are left out.
 *
 * @param open how many nobody has decided about; learners don't see those
 */
public record SongCases(UUID songId, int open, List<Line> lines) {

    public record Line(UUID id, int index, String text, List<Group> groups) {
    }

    /**
     * @param found       what the grammar rule proves
     * @param secondOpinion what the AI says without knowing ours; null: no answer
     * @param decision    null while open; NONE means learners see no case here
     * @param explanation what learners read; null if the decision differs from the rule
     */
    public record Group(UUID id, String text, int start, int end, GrammarCase found, CaseRule rule, String decidedBy,
                        SecondOpinion secondOpinion, CaseDecision decision, String explanation) {
    }
}
