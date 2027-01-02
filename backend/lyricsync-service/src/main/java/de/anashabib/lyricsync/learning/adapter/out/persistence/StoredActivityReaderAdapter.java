package de.anashabib.lyricsync.learning.adapter.out.persistence;

import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Progress;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Played;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Favourite;
import de.anashabib.lyricsync.learning.application.port.in.dto.LearnerExport.Answer;
import de.anashabib.lyricsync.learning.application.port.out.StoredActivityReader;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.FinishedSong;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Heard;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Review;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Started;
import de.anashabib.lyricsync.learning.application.port.out.dto.StoredActivity.Word;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class StoredActivityReaderAdapter implements StoredActivityReader {

    private final JdbcClient jdbc;

    @Override
    public StoredActivity of(UUID accountId) {
        Map<UUID, List<Heard>> heard = new HashMap<>();
        jdbc.sql("""
                        SELECT s.saved_word_id, s.song_id, s.line_id, s.created_at
                        FROM learning.sighting s JOIN learning.saved_word w ON w.id = s.saved_word_id
                        WHERE w.learner_id = ? ORDER BY s.created_at
                        """)
                .param(accountId)
                .query(row -> {
                    heard.computeIfAbsent(id(row, "saved_word_id"), word -> new ArrayList<>())
                            .add(new Heard(id(row, "song_id"), id(row, "line_id"), time(row, "created_at")));
                });
        Map<UUID, List<Answer>> answers = new HashMap<>();
        jdbc.sql("""
                        SELECT r.card_id, r.exercise, r.day, r.known, r.helped, r.mistake, r.reviewed_at
                        FROM learning.review_log r JOIN learning.review_card c ON c.id = r.card_id
                        WHERE c.learner_id = ? ORDER BY r.day, r.exercise
                        """)
                .param(accountId)
                .query(row -> {
                    answers.computeIfAbsent(id(row, "card_id"), card -> new ArrayList<>())
                            .add(new Answer(row.getString("exercise"), row.getObject("day", LocalDate.class), row.getBoolean("known"), row.getBoolean("helped"), row.getString("mistake"), time(row, "reviewed_at")));
                });
        Map<UUID, List<Progress>> exercises = new HashMap<>();
        jdbc.sql("""
                        SELECT g.* FROM learning.review_progress g JOIN learning.review_card c ON c.id = g.card_id
                        WHERE c.learner_id = ? ORDER BY g.exercise
                        """)
                .param(accountId)
                .query(row -> {
                    exercises.computeIfAbsent(id(row, "card_id"), card -> new ArrayList<>())
                            .add(new Progress(row.getString("exercise"), row.getInt("known_in_a_row"), row.getObject("due_on", LocalDate.class),
                                    time(row, "removed_at")));
                });
        return new StoredActivity(
                jdbc.sql("SELECT song_id, completed_at, times FROM learning.song_completion WHERE learner_id = ? ORDER BY completed_at, song_id")
                        .param(accountId).query((row, number) -> new FinishedSong(id(row, "song_id"), time(row, "completed_at"), row.getInt("times"))).list(),
                jdbc.sql("SELECT day FROM learning.song_day WHERE learner_id = ? ORDER BY day").param(accountId).query(LocalDate.class).list(),
                jdbc.sql("SELECT id, dictionary_entry_id, created_at FROM learning.saved_word WHERE learner_id = ? ORDER BY created_at, id")
                        .param(accountId).query((row, number) -> new Word(id(row, "id"), id(row, "dictionary_entry_id"),
                                time(row, "created_at"), heard.getOrDefault(id(row, "id"), List.of()))).list(),
                jdbc.sql("SELECT * FROM learning.review_card WHERE learner_id = ? ORDER BY created_at, id")
                        .param(accountId).query((row, number) -> new Review(id(row, "dictionary_entry_id"), exercises.getOrDefault(id(row, "id"), List.of()),
                                id(row, "song_id"), time(row, "created_at"), answers.getOrDefault(id(row, "id"), List.of()))).list(),
                jdbc.sql("SELECT song_id, added_at FROM learning.favourite WHERE learner_id = ? ORDER BY added_at, song_id")
                        .param(accountId).query((row, number) -> new Favourite(id(row, "song_id"), time(row, "added_at"))).list(),
                jdbc.sql("SELECT * FROM learning.started_song WHERE learner_id = ? ORDER BY played_at DESC, song_id")
                        .param(accountId).query((row, number) -> new Started(id(row, "song_id"), row.getInt("position_ms"),
                                time(row, "played_at"), time(row, "removed_at"))).list(),
                jdbc.sql("SELECT song_id, played_on FROM learning.played_song WHERE learner_id = ? ORDER BY played_at DESC, song_id")
                        .param(accountId).query((row, number) -> new Played(id(row, "song_id"), row.getObject("played_on", LocalDate.class))).list());
    }

    private static UUID id(ResultSet row, String column) throws SQLException {
        return row.getObject(column, UUID.class);
    }

    private static Instant time(ResultSet row, String column) throws SQLException {
        Timestamp time = row.getTimestamp(column);
        return time == null ? null : time.toInstant();
    }
}
