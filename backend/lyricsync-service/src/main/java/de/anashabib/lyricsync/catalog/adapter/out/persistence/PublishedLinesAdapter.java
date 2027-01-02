package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.PublishedLines;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
class PublishedLinesAdapter implements PublishedLines {

    private static final Set<String> ARTICLES = Set.of("der", "die", "das", "den", "dem", "des");
    private static final Set<String> BEFORE_A_NOUN = Set.of("ADJ", "ADV", "NUM");

    private final JdbcTemplate jdbc;
    private final String audioBaseUrl;

    PublishedLinesAdapter(JdbcTemplate jdbc, @Value("${app.storage.public-base-url}") String audioBaseUrl) {
        this.jdbc = jdbc;
        this.audioBaseUrl = audioBaseUrl;
    }

    @Override
    public Optional<WordPlace> placeOf(UUID tokenId) {
        return jdbc.query("""
                SELECT s.id AS song_id, l.id AS line_id, t.dictionary_entry_id
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                JOIN catalog.song s ON s.id = l.song_id
                WHERE t.id = ? AND s.status = 'PUBLISHED'
                """, (row, number) -> new WordPlace(row.getObject("song_id", UUID.class), row.getObject("line_id", UUID.class),
                row.getObject("dictionary_entry_id", UUID.class)), tokenId).stream().findFirst();
    }

    @Override
    public Map<UUID, Line> of(Collection<UUID> lineIds) {
        Map<UUID, Map<UUID, List<String>>> chosen = chosenMeanings(lineIds);
        Map<UUID, Line> lines = new HashMap<>();
        jdbc.query("""
                SELECT l.id, s.slug, s.title, l.raw_text, l.contextual_translation
                FROM catalog.song_line l
                JOIN catalog.song s ON s.id = l.song_id
                WHERE l.id = ANY (?) AND s.status = 'PUBLISHED'
                """,
                statement -> setIds(statement, lineIds),
                row -> {
                    lines.put(row.getObject("id", UUID.class), line(row, chosen));
                });
        return lines;
    }

    @Override
    public Map<UUID, Clip> clips(Collection<UUID> lineIds) {
        Map<UUID, List<MarkedWord>> words = new HashMap<>();
        Map<UUID, Article> open = new HashMap<>(); // the article whose noun hasn't come yet
        jdbc.query("""
                SELECT line_id, dictionary_entry_id, surface, part_of_speech, char_start, char_end
                FROM catalog.token
                WHERE line_id = ANY (?)
                ORDER BY line_id, token_index
                """, statement -> setIds(statement, lineIds),
                row -> {
                    UUID line = row.getObject("line_id", UUID.class);
                    UUID entry = row.getObject("dictionary_entry_id", UUID.class);
                    String type = row.getString("part_of_speech");
                    int start = row.getInt("char_start");
                    int end = row.getInt("char_end");
                    if (entry != null) {
                        words.computeIfAbsent(line, id -> new ArrayList<>())
                                .add(new MarkedWord(entry, start, end, type.equals("NOUN") ? open.get(line) : null));
                    }
                    if (type.equals("DET") && ARTICLES.contains(row.getString("surface").toLowerCase(Locale.GERMAN))) {
                        open.put(line, new Article(start, end));
                    } else if (!BEFORE_A_NOUN.contains(type)) {
                        open.remove(line);
                    }
                });
        Map<UUID, Map<UUID, List<String>>> chosen = chosenMeanings(lineIds);
        Map<UUID, Clip> clips = new HashMap<>();
        jdbc.query("""
                SELECT l.id, s.slug, s.title, l.raw_text, l.contextual_translation, s.audio_key, l.start_ms, l.end_ms
                FROM catalog.song_line l
                JOIN catalog.song s ON s.id = l.song_id
                WHERE l.id = ANY (?) AND s.status = 'PUBLISHED'
                """, statement -> setIds(statement, lineIds),
                row -> {
                    UUID id = row.getObject("id", UUID.class);
                    clips.put(id, new Clip(line(row, chosen), audioBaseUrl + "/" + row.getString("audio_key"),
                            row.getInt("start_ms"), row.getInt("end_ms"), words.getOrDefault(id, List.of())));
                });
        return clips;
    }

    @Override
    public List<SongWord> wordsOf(UUID songId) {
        return jdbc.query("""
                SELECT t.dictionary_entry_id, l.id AS line_id, t.part_of_speech
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                JOIN catalog.song s ON s.id = l.song_id
                WHERE s.id = ? AND s.status = 'PUBLISHED' AND t.dictionary_entry_id IS NOT NULL
                ORDER BY l.line_index, t.token_index
                """, (row, number) -> new SongWord(row.getObject("dictionary_entry_id", UUID.class),
                row.getObject("line_id", UUID.class), row.getString("part_of_speech")), songId);
    }

    @Override
    public List<WordPlace> randomWords(String level, Set<String> partsOfSpeech, Set<UUID> without, int most) {
        return jdbc.query("""
                SELECT song_id, line_id, dictionary_entry_id
                FROM (SELECT DISTINCT ON (t.dictionary_entry_id) t.dictionary_entry_id, l.id AS line_id, s.id AS song_id,
                             (s.cefr_level = CAST(? AS text)) IS TRUE AS fits
                      FROM catalog.token t
                      JOIN catalog.song_line l ON l.id = t.line_id
                      JOIN catalog.song s ON s.id = l.song_id
                      WHERE s.status = 'PUBLISHED' AND t.part_of_speech = ANY (?) AND t.dictionary_entry_id IS NOT NULL
                        AND t.dictionary_entry_id <> ALL (?)
                      ORDER BY t.dictionary_entry_id, fits DESC, random()) AS word
                ORDER BY fits DESC, random()
                LIMIT ?
                """, statement -> {
                    statement.setString(1, level);
                    statement.setArray(2, statement.getConnection().createArrayOf("text", partsOfSpeech.toArray()));
                    statement.setArray(3, statement.getConnection().createArrayOf("uuid", without.toArray()));
                    statement.setInt(4, most);
                },
                (row, number) -> new WordPlace(row.getObject("song_id", UUID.class), row.getObject("line_id", UUID.class),
                        row.getObject("dictionary_entry_id", UUID.class)));
    }

    @Override
    public Map<UUID, SungWord> wordsIn(UUID songId, Collection<UUID> tokenIds) {
        Map<UUID, SungWord> words = new HashMap<>();
        jdbc.query("""
                SELECT t.id, t.dictionary_entry_id,
                       CASE WHEN t.dictionary_entry_id IS NULL THEN t.surface ELSE coalesce(t.separable_lemma, t.lemma) END AS text
                FROM catalog.token t
                JOIN catalog.song_line l ON l.id = t.line_id
                JOIN catalog.song s ON s.id = l.song_id
                WHERE t.id = ANY (?) AND s.id = ? AND s.status = 'PUBLISHED'
                """, statement -> {
                    setIds(statement, tokenIds);
                    statement.setObject(2, songId);
                },
                row -> {
                    words.put(row.getObject("id", UUID.class), new SungWord(row.getObject("dictionary_entry_id", UUID.class), row.getString("text")));
                });
        return words;
    }

    @Override
    public Set<UUID> linesIn(UUID songId, Collection<UUID> lineIds) {
        Set<UUID> lines = new HashSet<>();
        jdbc.query("""
                SELECT l.id FROM catalog.song_line l JOIN catalog.song s ON s.id = l.song_id
                WHERE l.id = ANY (?) AND s.id = ? AND s.status = 'PUBLISHED'
                """, statement -> {
                    setIds(statement, lineIds);
                    statement.setObject(2, songId);
                },
                row -> {
                    lines.add(row.getObject("id", UUID.class));
                });
        return lines;
    }

    private Map<UUID, Map<UUID, List<String>>> chosenMeanings(Collection<UUID> lineIds) {
        Map<UUID, Map<UUID, List<String>>> chosen = new HashMap<>();
        jdbc.query("""
                SELECT line_id, dictionary_entry_id, meanings
                FROM catalog.token
                WHERE line_id = ANY (?) AND meanings IS NOT NULL
                ORDER BY line_id, token_index
                """, statement -> setIds(statement, lineIds),
                row -> {
                    chosen.computeIfAbsent(row.getObject("line_id", UUID.class), line -> new HashMap<>())
                            .putIfAbsent(row.getObject("dictionary_entry_id", UUID.class), List.of((String[]) row.getArray("meanings").getArray()));
                });
        return chosen;
    }

    private static Line line(ResultSet row, Map<UUID, Map<UUID, List<String>>> chosen) throws SQLException {
        return new Line(row.getString("slug"), row.getString("title"), row.getString("raw_text"), row.getString("contextual_translation"),
                chosen.getOrDefault(row.getObject("id", UUID.class), Map.of()));
    }

    private static void setIds(PreparedStatement statement, Collection<UUID> ids) throws SQLException {
        statement.setArray(1, statement.getConnection().createArrayOf("uuid", ids.toArray()));
    }
}
