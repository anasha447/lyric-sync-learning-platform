package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.SongSearchPort;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.search.SongSearch;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Reads every published song for each search, without an index: a few hundred short titles take a few
 * milliseconds. catalog.search_text (V24) spells the titles and the typed text in the same way.
 */
@Repository
@RequiredArgsConstructor
class SongSearchAdapter implements SongSearchPort {

    private static final double SIMILAR = 0.45; // chosen with the examples in SongSearchAdapterTest

    private static final String PUBLISHED = """
            FROM (SELECT s.id, s.slug, s.title, a.name AS artist, s.cefr_level, s.duration_ms, s.cover_key,
                         catalog.search_text(s.title) AS plain_title, catalog.search_text(a.name) AS plain_artist,
                         catalog.search_text(:text) AS typed
                  FROM catalog.song s JOIN catalog.artist a ON a.id = s.artist_id
                  WHERE s.status = 'PUBLISHED') song
            """;
    private static final String MATCHING = PUBLISHED + """
            WHERE (cardinality(:levels::text[]) = 0 OR cefr_level = ANY (:levels::text[]))
              AND NOT EXISTS (SELECT 1 FROM unnest(:words::text[]) word
                              WHERE plain_title || ' ' || plain_artist NOT LIKE '%' || catalog.search_text(word) || '%')
            """;

    private final JdbcClient jdbc;

    @Override
    @Transactional(readOnly = true)
    public SongPage<SongSummary> find(SongSearch search, int page, int size) {
        List<SongSummary> songs = asking(search, "SELECT * " + MATCHING + """
                ORDER BY CASE WHEN plain_title LIKE typed || '%' THEN 0
                              WHEN plain_title LIKE '% ' || typed || '%' THEN 1
                              WHEN plain_title LIKE '%' || typed || '%' THEN 2 ELSE 3 END, title, slug
                LIMIT :size OFFSET :skip
                """)
                .param("size", size).param("skip", (long) page * size)
                .query(SongSearchAdapter::song).list();
        long total = asking(search, "SELECT count(*) " + MATCHING).query(Long.class).single();
        return new SongPage<>(songs, page, size, total);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SongSummary> similarTo(String text, int limit) {
        return jdbc.sql("SELECT * FROM (SELECT *, greatest(catalog.word_similarity(typed, plain_title), "
                        + "catalog.word_similarity(typed, plain_artist)) AS score " + PUBLISHED + """
                ) scored WHERE score >= :similar ORDER BY score DESC, title, slug LIMIT :limit
                """)
                .param("text", text).param("similar", SIMILAR).param("limit", limit)
                .query(SongSearchAdapter::song).list();
    }

    private JdbcClient.StatementSpec asking(SongSearch search, String sql) {
        return jdbc.sql(sql)
                .param("text", search.text())
                .param("levels", search.levels().stream().map(CefrLevel::name).toArray(String[]::new))
                .param("words", search.words().toArray(String[]::new));
    }

    private static SongSummary song(ResultSet row, int number) throws SQLException {
        return new SongSummary(row.getObject("id", UUID.class), row.getString("slug"), row.getString("title"),
                row.getString("artist"), CefrLevel.fromCode(row.getString("cefr_level")), row.getInt("duration_ms"),
                row.getString("cover_key"));
    }
}
