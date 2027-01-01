package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.out.LyricsCheckRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.LyricsMark;
import de.anashabib.lyricsync.catalog.domain.model.enums.LyricsCheckState;
import de.anashabib.lyricsync.catalog.domain.model.enums.MarkDecision;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class LyricsCheckPersistenceAdapter implements LyricsCheckRepositoryPort {

    private final JdbcTemplate jdbc;

    @Override
    public boolean start(UUID songId, UUID checkId, Instant now) {
        return jdbc.update("""
                INSERT INTO catalog.lyrics_check (song_id, id, state, started_at) VALUES (?, ?, 'WAITING', ?)
                ON CONFLICT (song_id) DO UPDATE SET id = excluded.id, state = excluded.state, started_at = excluded.started_at
                    WHERE lyrics_check.state NOT IN ('WAITING', 'RUNNING')
                """, songId, checkId, Timestamp.from(now)) == 1;
    }

    @Override
    public boolean take(UUID checkId) {
        return jdbc.update("UPDATE catalog.lyrics_check SET state = 'RUNNING' WHERE id = ? AND state = 'WAITING'", checkId) == 1;
    }

    @Override
    public boolean finish(UUID checkId, LyricsCheckState end) {
        return jdbc.update("UPDATE catalog.lyrics_check SET state = ? WHERE id = ? AND state = 'RUNNING'", end.name(), checkId) == 1;
    }

    @Override
    public void giveUpStartedBefore(Instant limit) {
        jdbc.update("UPDATE catalog.lyrics_check SET state = 'UNAVAILABLE' WHERE state IN ('WAITING', 'RUNNING') AND started_at < ?",
                Timestamp.from(limit));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LyricsCheckState> stateOf(UUID songId) {
        return jdbc.queryForList("SELECT state FROM catalog.lyrics_check WHERE song_id = ?", String.class, songId).stream()
                .findFirst().map(LyricsCheckState::valueOf);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LyricsMark> marksOf(UUID songId) {
        return jdbc.query("SELECT * FROM catalog.lyrics_mark WHERE song_id = ? ORDER BY line_text, char_start", (row, number) -> {
            String decision = row.getString("decision");
            return new LyricsMark(row.getObject("id", UUID.class), row.getString("line_text"), row.getInt("char_start"),
                    row.getString("wrong"), List.of((String[]) row.getArray("suggestions").getArray()), row.getString("reason"),
                    decision == null ? null : MarkDecision.valueOf(decision), row.getString("correction"), row.getBoolean("whole_line"));
        }, songId);
    }

    @Override
    public void replaceOpenMarks(UUID songId, List<LyricsMark> found) {
        jdbc.update("DELETE FROM catalog.lyrics_mark WHERE song_id = ? AND decision IS NULL", songId);
        List<LyricsMark> kept = new ArrayList<>(marksOf(songId));
        for (LyricsMark mark : found) {
            if (kept.stream().noneMatch(mark::overlaps)) {
                kept.add(mark);
                jdbc.update("""
                        INSERT INTO catalog.lyrics_mark (id, song_id, line_text, char_start, wrong, suggestions, reason)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, mark.id(), songId, mark.line(), mark.start(), mark.wrong(), mark.suggestions().toArray(String[]::new),
                        mark.reason());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> songOf(UUID markId) {
        return jdbc.queryForList("SELECT song_id FROM catalog.lyrics_mark WHERE id = ?", UUID.class, markId).stream().findFirst();
    }

    @Override
    public void decide(UUID markId, MarkDecision decision, String correction, boolean wholeLine) {
        jdbc.update("UPDATE catalog.lyrics_mark SET decision = ?, correction = ?, whole_line = ? WHERE id = ?",
                decision == null ? null : decision.name(), correction, wholeLine, markId);
    }

    @Override
    public void removeAccepted(UUID songId) {
        jdbc.update("DELETE FROM catalog.lyrics_mark WHERE song_id = ? AND decision = 'ACCEPTED'", songId);
    }
}
