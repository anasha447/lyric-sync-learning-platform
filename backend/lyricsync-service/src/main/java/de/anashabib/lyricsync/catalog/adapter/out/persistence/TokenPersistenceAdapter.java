package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.catalog.domain.model.enums.MatchStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Array;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/** Plain SQL: a song has hundreds of tokens, and they are only ever replaced as a whole. */
@Component
@RequiredArgsConstructor
class TokenPersistenceAdapter implements TokenRepositoryPort {

    private static final TypeReference<Map<String, String>> MORPH = new TypeReference<>() {
    };

    private static final Map<String, String> GENDERS = Map.of("MASCULINE", "Masc", "FEMININE", "Fem", "NEUTER", "Neut");

    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    @Override
    @Transactional
    public void replace(Song song, SongAnalysis analysis) {
        jdbc.update("""
                DELETE FROM catalog.token WHERE line_id IN (SELECT id FROM catalog.song_line WHERE song_id = ?)
                """, song.id());

        List<Object[]> rows = new ArrayList<>();
        analysis.tokensByLine().forEach((lineIndex, tokens) -> {
            UUID lineId = song.lines().get(lineIndex).id();
            // ids are chosen here, because both halves of a split verb point at each other
            List<UUID> ids = Stream.generate(UUID::randomUUID).limit(tokens.size()).toList();
            for (Token token : tokens) {
                rows.add(new Object[]{
                        ids.get(token.index()), lineId, token.index(), token.surface(), token.lemma(),
                        token.partOfSpeech(), json.writeValueAsString(token.morph()), token.charStart(), token.charEnd(),
                        token.separableLemma(), token.partnerIndex() == null ? null : ids.get(token.partnerIndex()),
                        token.dictionaryEntryId(), token.matchStatus().name()});
            }
        });
        jdbc.batchUpdate("""
                INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph,
                                           char_start, char_end, separable_lemma, partner_token_id,
                                           dictionary_entry_id, match_status)
                VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?)
                """, rows);
        applyCorrections(song.id());
    }

    @Override
    @Transactional
    public void correct(UUID songId, List<Correction> corrections) {
        jdbc.batchUpdate("""
                INSERT INTO catalog.word_correction (line_id, char_start, surface, dictionary_entry_id, lemma, gender, meanings)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (line_id, char_start) DO UPDATE SET surface = excluded.surface, lemma = excluded.lemma,
                    dictionary_entry_id = excluded.dictionary_entry_id, gender = excluded.gender, meanings = excluded.meanings
                """, corrections, 100, (statement, correction) -> {
            EntryChoice entry = correction.entry();
            statement.setObject(1, correction.lineId());
            statement.setInt(2, correction.word().charStart());
            statement.setString(3, correction.word().surface());
            statement.setObject(4, entry == null ? null : entry.id(), Types.OTHER);
            statement.setString(5, entry == null ? null : entry.lemma());
            statement.setString(6, entry == null || entry.gender() == null ? null : GENDERS.get(entry.gender()));
            statement.setArray(7, correction.meanings() == null ? null
                    : statement.getConnection().createArrayOf("text", correction.meanings().toArray()));
        });
        applyCorrections(songId);
    }

    /** The same change right after a correction and after every new analysis. As in Token.linkedTo, half of a split verb keeps its lemma. */
    private void applyCorrections(UUID songId) {
        jdbc.update("""
                UPDATE catalog.token t
                SET dictionary_entry_id = c.dictionary_entry_id,
                    match_status = CASE WHEN c.dictionary_entry_id IS NULL THEN 'IGNORED' ELSE 'MATCHED' END,
                    meanings = c.meanings,
                    lemma = CASE WHEN t.partner_token_id IS NULL THEN coalesce(c.lemma, t.lemma) ELSE t.lemma END,
                    separable_lemma = CASE WHEN t.partner_token_id IS NOT NULL THEN coalesce(c.lemma, t.separable_lemma) END,
                    morph = CASE WHEN c.dictionary_entry_id IS NULL THEN t.morph
                                 WHEN c.gender IS NULL THEN t.morph - 'Gender'
                                 ELSE jsonb_set(t.morph, '{Gender}', to_jsonb(c.gender::text)) END
                FROM catalog.word_correction c
                JOIN catalog.song_line l ON l.id = c.line_id
                WHERE l.song_id = ? AND t.line_id = c.line_id AND t.char_start = c.char_start AND t.surface = c.surface
                """, songId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> songOf(UUID tokenId) {
        return jdbc.queryForList("""
                SELECT l.song_id FROM catalog.token t JOIN catalog.song_line l ON l.id = t.line_id WHERE t.id = ?
                """, UUID.class, tokenId).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> unmatchedWords(UUID songId) {
        return jdbc.queryForList("""
                SELECT t.surface FROM catalog.token t JOIN catalog.song_line l ON l.id = t.line_id
                WHERE l.song_id = ? AND t.match_status = 'UNMATCHED'
                GROUP BY t.surface ORDER BY min(l.line_index * 1000 + t.token_index)
                """, String.class, songId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, List<StoredToken>> findBySong(UUID songId) {
        Map<Integer, List<StoredToken>> byLine = new HashMap<>();
        jdbc.query("""
                SELECT l.line_index, t.*, partner.token_index AS partner_index, c.line_id IS NOT NULL AS corrected
                FROM catalog.song_line l
                JOIN catalog.token t ON t.line_id = l.id
                LEFT JOIN catalog.token partner ON partner.id = t.partner_token_id
                LEFT JOIN catalog.word_correction c
                       ON c.line_id = t.line_id AND c.char_start = t.char_start AND c.surface = t.surface
                WHERE l.song_id = ?
                ORDER BY l.line_index, t.token_index
                """, row -> {
            Token token = new Token(row.getInt("token_index"), row.getString("surface"),
                    row.getInt("char_start"), row.getInt("char_end"), row.getString("lemma"), row.getString("part_of_speech"),
                    json.readValue(row.getString("morph"), MORPH), row.getObject("partner_index", Integer.class),
                    row.getString("separable_lemma"), row.getObject("dictionary_entry_id", UUID.class));
            Array chosen = row.getArray("meanings");
            byLine.computeIfAbsent(row.getInt("line_index"), line -> new ArrayList<>()).add(new StoredToken(
                    row.getObject("id", UUID.class), row.getObject("partner_token_id", UUID.class), token,
                    MatchStatus.valueOf(row.getString("match_status")), chosen == null ? null : List.of((String[]) chosen.getArray()),
                    row.getBoolean("corrected")));
        }, songId);
        return byLine;
    }
}
