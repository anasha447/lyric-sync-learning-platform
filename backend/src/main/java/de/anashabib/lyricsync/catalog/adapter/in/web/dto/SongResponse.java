package de.anashabib.lyricsync.catalog.adapter.in.web.dto;

import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;

import java.util.List;
import java.util.UUID;

/**
 * What the admin API returns for a song. A separate shape from the domain record, so the
 * domain can change without breaking clients, and values read the way requests write them
 * ({@code "written_permission"}, not {@code "WRITTEN_PERMISSION"}).
 *
 * @param wordsWithoutMeaning what the admin is warned about; filled once the analysis is done
 */
public record SongResponse(
        UUID id,
        String slug,
        String title,
        String artist,
        String language,
        String level,
        int durationMs,
        String status,
        String failureReason,
        String licenseType,
        String licenseNote,
        String audioKey,
        String audioUrl,
        String coverUrl,
        String coverNote,
        Long version,
        List<String> wordsWithoutMeaning,
        List<Line> lines
) {
    public record Line(UUID id, int index, String text, int startMs, int endMs, boolean instrumental, String translation) {
        static Line from(SongLine line) {
            return new Line(line.id(), line.lineIndex(), line.rawText(), line.startMs(), line.endMs(), line.instrumental(),
                    line.contextualTranslation());
        }
    }

    public static SongResponse from(Song song, String artist, List<String> wordsWithoutMeaning, String mediaBaseUrl) {
        return new SongResponse(
                song.id(), song.slug().value(), song.title(), artist, song.languageCode(),
                song.cefrLevel() == null ? null : song.cefrLevel().name(), song.durationMs(),
                song.status().name(), song.failureReason(), song.licenseType().dbValue(), song.licenseNote(), song.audioKey().value(),
                mediaBaseUrl + "/" + song.audioKey().value(),
                song.cover() == null ? null : mediaBaseUrl + "/" + song.cover().key().value(),
                song.cover() == null ? null : song.cover().note(),
                song.version(), wordsWithoutMeaning, song.lines().stream().map(Line::from).toList());
    }
}
