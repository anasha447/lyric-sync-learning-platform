package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.domain.model.enums.SecondOpinion;
import de.anashabib.lyricsync.catalog.application.port.out.CaseRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.CaseGroup;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseDecision;
import de.anashabib.lyricsync.catalog.domain.model.enums.CaseRule;
import de.anashabib.lyricsync.catalog.domain.model.enums.GrammarCase;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class CasePersistenceAdapter implements CaseRepositoryPort {

    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void replace(Song song, SongAnalysis analysis) {
        jdbc.update("DELETE FROM catalog.case_group WHERE line_id IN (SELECT id FROM catalog.song_line WHERE song_id = ?)", song.id());
        List<Object[]> rows = new ArrayList<>();
        analysis.casesByLine().forEach((line, groups) -> groups.forEach(group -> rows.add(new Object[]{
                UUID.randomUUID(), song.lines().get(line).id(), group.charStart(), group.charEnd(), group.surface(),
                group.wordCase().name(), group.rule().name(), group.decidedBy(),
                group.secondOpinion() == null ? null : group.secondOpinion().name()})));
        jdbc.batchUpdate("""
                INSERT INTO catalog.case_group (id, line_id, char_start, char_end, surface, word_case, rule, decided_by, second_opinion)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, rows);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, List<StoredCase>> findBySong(UUID songId) {
        Map<Integer, List<StoredCase>> byLine = new HashMap<>();
        jdbc.query("""
                SELECT l.line_index, g.*, d.decision
                FROM catalog.song_line l
                JOIN catalog.case_group g ON g.line_id = l.id
                LEFT JOIN catalog.case_decision d
                       ON d.line_id = g.line_id AND d.char_start = g.char_start AND d.surface = g.surface
                WHERE l.song_id = ?
                ORDER BY l.line_index, g.char_start
                """, row -> {
            String decision = row.getString("decision");
            String opinion = row.getString("second_opinion");
            byLine.computeIfAbsent(row.getInt("line_index"), line -> new ArrayList<>()).add(new StoredCase(
                    row.getObject("id", UUID.class),
                    new CaseGroup(row.getInt("char_start"), row.getInt("char_end"), row.getString("surface"),
                            GrammarCase.valueOf(row.getString("word_case")), CaseRule.valueOf(row.getString("rule")), row.getString("decided_by"),
                            opinion == null ? null : SecondOpinion.valueOf(opinion)),
                    decision == null ? null : CaseDecision.valueOf(decision)));
        }, songId);
        return byLine;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> songOf(UUID caseId) {
        return jdbc.queryForList("""
                SELECT l.song_id FROM catalog.case_group g JOIN catalog.song_line l ON l.id = g.line_id WHERE g.id = ?
                """, UUID.class, caseId).stream().findFirst();
    }

    @Override
    @Transactional
    public void decide(UUID caseId, CaseDecision decision) {
        jdbc.update("""
                INSERT INTO catalog.case_decision (line_id, char_start, surface, decision)
                SELECT line_id, char_start, surface, ? FROM catalog.case_group WHERE id = ?
                ON CONFLICT (line_id, char_start) DO UPDATE SET surface = excluded.surface, decision = excluded.decision
                """, decision.name(), caseId);
    }

    @Override
    @Transactional
    public void confirmOpen(UUID songId, boolean unchecked) {
        // a decision about other words at this place, from an older analysis, doesn't count
        jdbc.update("""
                INSERT INTO catalog.case_decision (line_id, char_start, surface, decision)
                SELECT g.line_id, g.char_start, g.surface, g.word_case
                FROM catalog.case_group g JOIN catalog.song_line l ON l.id = g.line_id
                WHERE l.song_id = ? AND (g.second_opinion = g.word_case OR (? AND g.second_opinion IS NULL))
                ON CONFLICT (line_id, char_start) DO UPDATE SET surface = excluded.surface, decision = excluded.decision
                    WHERE case_decision.surface <> excluded.surface
                """, songId, unchecked);
    }
}
