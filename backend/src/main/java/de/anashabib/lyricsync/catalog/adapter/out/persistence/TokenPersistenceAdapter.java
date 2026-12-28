package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/** Plain SQL: a song has hundreds of tokens, and they are only ever replaced as a whole. */
@Component
@RequiredArgsConstructor
class TokenPersistenceAdapter implements TokenRepositoryPort {

    private static final TypeReference<Map<String, String>> MORPH = new TypeReference<>() {
    };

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
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, List<StoredToken>> findBySong(UUID songId) {
        Map<Integer, List<StoredToken>> byLine = new HashMap<>();
        jdbc.query("""
                SELECT l.line_index, t.*, partner.token_index AS partner_index
                FROM catalog.song_line l
                JOIN catalog.token t ON t.line_id = l.id
                LEFT JOIN catalog.token partner ON partner.id = t.partner_token_id
                WHERE l.song_id = ?
                ORDER BY l.line_index, t.token_index
                """, row -> {
            Token token = new Token(row.getInt("token_index"), row.getString("surface"),
                    row.getInt("char_start"), row.getInt("char_end"), row.getString("lemma"), row.getString("part_of_speech"),
                    json.readValue(row.getString("morph"), MORPH), row.getObject("partner_index", Integer.class),
                    row.getString("separable_lemma"), row.getObject("dictionary_entry_id", UUID.class));
            byLine.computeIfAbsent(row.getInt("line_index"), line -> new ArrayList<>()).add(new StoredToken(
                    row.getObject("id", UUID.class), row.getObject("partner_token_id", UUID.class), token));
        }, songId);
        return byLine;
    }
}
