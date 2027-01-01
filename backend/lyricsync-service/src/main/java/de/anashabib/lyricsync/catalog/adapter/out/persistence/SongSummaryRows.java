package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** A song card out of a plain SQL row with the columns id, slug, title, artist, cefr_level, duration_ms and cover_key. */
final class SongSummaryRows {

    private SongSummaryRows() {
    }

    static SongSummary read(ResultSet row, int number) throws SQLException {
        return new SongSummary(row.getObject("id", UUID.class), row.getString("slug"), row.getString("title"),
                row.getString("artist"), CefrLevel.fromCode(row.getString("cefr_level")), row.getInt("duration_ms"),
                row.getString("cover_key"));
    }
}
