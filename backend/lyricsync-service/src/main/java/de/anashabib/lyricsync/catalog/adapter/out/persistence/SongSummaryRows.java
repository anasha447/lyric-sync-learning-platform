package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** A song card out of a plain SQL row with the columns id, slug, title, artist, cefr_level, duration_ms and cover_key, and {@link #CATEGORIES}. */
final class SongSummaryRows {

    /** The categories of the song "s" as one more column, so a page of songs stays one query. */
    static final String CATEGORIES = """
            ARRAY(SELECT ARRAY[c.id::text, c.slug, c.name] FROM catalog.category c
                  JOIN catalog.song_category sc ON sc.category_id = c.id
                  WHERE sc.song_id = s.id ORDER BY lower(c.name)) AS categories""";

    private SongSummaryRows() {
    }

    static SongSummary read(ResultSet row, int number) throws SQLException {
        return new SongSummary(row.getObject("id", UUID.class), row.getString("slug"), row.getString("title"),
                row.getString("artist"), CefrLevel.fromCode(row.getString("cefr_level")), row.getInt("duration_ms"),
                row.getString("cover_key"), categories(row));
    }

    private static List<Category> categories(ResultSet row) throws SQLException {
        // without categories the driver returns an empty String[], not an empty String[][]
        return Arrays.stream((Object[]) row.getArray("categories").getArray())
                .map(String[].class::cast)
                .map(category -> new Category(UUID.fromString(category[0]), new Slug(category[1]), category[2]))
                .toList();
    }
}
