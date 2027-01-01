package de.anashabib.lyricsync.catalog.application.port.out;

import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongSummary;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;

public interface SongOverviewPort {

    /** All songs, the newest first. */
    SongPage<AdminSongSummary> findAll(AdminSongOrder order, int page, int size);
}
