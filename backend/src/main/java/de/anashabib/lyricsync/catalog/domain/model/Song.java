package de.anashabib.lyricsync.catalog.domain.model;

import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.LicenseType;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import de.anashabib.lyricsync.catalog.domain.model.enums.SyncGranularity;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A recording with its timed lines, artist, level and license. Immutable: a status change
 * returns a new Song. The constructor refuses any combination that can't exist, so code
 * holding a Song never has to re-check it.
 *
 * @param cefrLevel   optional until publishing
 * @param failureReason set exactly when the status is FAILED
 * @param cover       null when the song uses generated artwork
 * @param run         set exactly when the status is PROCESSING: the analysis it waits for
 * @param version     null until saved; the database bumps it on every update (used as the ETag)
 * @param publishedAt set exactly when the status is PUBLISHED
 */
public record Song(
        UUID id,
        Slug slug,
        String title,
        UUID artistId,
        String languageCode,
        CefrLevel cefrLevel,
        int durationMs,
        SongStatus status,
        String failureReason,
        AnalysisRun run,
        LicenseType licenseType,
        String licenseNote,
        AudioKey audioKey,
        Cover cover,
        SyncGranularity syncGranularity,
        List<SongLine> lines,
        Long version,
        Instant createdAt,
        Instant publishedAt
) {
    public Song {
        require(!isBlank(title), "A song needs a title");
        require(slug != null, "A song needs a slug");
        require(artistId != null, "A song needs an artist");
        require(!isBlank(languageCode), "A song needs a language");
        require(durationMs > 0, "Duration must be positive, was " + durationMs + "ms");
        require(status != null, "A song needs a status");
        require(licenseType != null, "A song needs a license");
        require(!isBlank(licenseNote), "A song needs a license note: source, attribution or permission");
        require(audioKey != null, "A song needs audio");
        require(syncGranularity != null, "A song needs a sync granularity");
        require(lines != null && !lines.isEmpty(), "A song needs at least one line");
        lines = List.copyOf(lines);
        checkLines(lines, durationMs);

        require((status == SongStatus.FAILED) == !isBlank(failureReason),
                "A failure reason belongs to a FAILED song, and a FAILED song needs one");
        require((status == SongStatus.PROCESSING) == (run != null),
                "A run belongs to a PROCESSING song, and a PROCESSING song needs one");
        require((status == SongStatus.PUBLISHED) == (publishedAt != null),
                "A publish date belongs to a PUBLISHED song, and a PUBLISHED song needs one");
        require(status != SongStatus.PUBLISHED || cefrLevel != null, "A published song needs a level");
    }

    /** A new song, stored but not yet sent for analysis. */
    public static Song draft(Slug slug, String title, UUID artistId, CefrLevel cefrLevel, int durationMs,
                             LicenseType licenseType, String licenseNote, AudioKey audioKey,
                             List<SongLine> lines) {
        return new Song(null, slug, title, artistId, "de", cefrLevel, durationMs, SongStatus.DRAFT, null, null,
                licenseType, licenseNote, audioKey, null, SyncGranularity.LINE, lines, null, null, null);
    }

    /** Also for a song that was analysed before: the dictionary or the translations may have been missing. */
    public Song submitForAnalysis(AnalysisRun newRun) {
        requireStatus(SongStatus.DRAFT, SongStatus.FAILED, SongStatus.READY_FOR_REVIEW);
        return withStatus(SongStatus.PROCESSING, null, newRun, null);
    }

    public Song analysisSucceeded() {
        requireStatus(SongStatus.PROCESSING);
        return withStatus(SongStatus.READY_FOR_REVIEW, null, null, null);
    }

    public Song analysisFailed(String reason) {
        requireStatus(SongStatus.PROCESSING);
        return withStatus(SongStatus.FAILED, reason, null, null);
    }

    /** False for an answer to an earlier run, and once the song no longer waits. */
    public boolean isInRun(UUID runId) {
        return run != null && run.id().equals(runId);
    }

    /** @param wordsWithoutMeaning words that an admin still has to link, or mark as words without a meaning */
    public Song publish(Instant now, List<String> wordsWithoutMeaning) {
        requireStatus(SongStatus.READY_FOR_REVIEW);
        if (cefrLevel == null) {
            throw new IllegalStateException("Set a level before publishing");
        }
        if (!wordsWithoutMeaning.isEmpty()) {
            throw new IllegalStateException("Check the words without a meaning before publishing: "
                    + String.join(", ", wordsWithoutMeaning.subList(0, Math.min(5, wordsWithoutMeaning.size())))
                    + (wordsWithoutMeaning.size() > 5 ? " and " + (wordsWithoutMeaning.size() - 5) + " more" : ""));
        }
        return withStatus(SongStatus.PUBLISHED, null, null, now);
    }

    public Song unpublish() {
        requireStatus(SongStatus.PUBLISHED);
        return withStatus(SongStatus.READY_FOR_REVIEW, null, null, null);
    }

    /** @param byText the translation of each line's text; lines that have one already keep it */
    public Song withTranslations(Map<String, String> byText) {
        return withLines(lines.stream()
                .map(line -> line.needsTranslation() ? line.withTranslation(byText.get(line.rawText())) : line)
                .toList());
    }

    /** What is null stays as it is. The slug never changes: it is the song's address. */
    public Song corrected(String newTitle, UUID newArtistId, CefrLevel newLevel, LicenseType newLicense, String newLicenseNote) {
        return new Song(id, slug, newTitle == null ? title : newTitle.strip(), newArtistId == null ? artistId : newArtistId,
                languageCode, newLevel == null ? cefrLevel : newLevel, durationMs, status, failureReason, run,
                newLicense == null ? licenseType : newLicense, newLicenseNote == null ? licenseNote : newLicenseNote.strip(),
                audioKey, cover, syncGranularity, lines, version, createdAt, publishedAt);
    }

    /** @param newCover null for generated artwork */
    public Song withCover(Cover newCover) {
        return new Song(id, slug, title, artistId, languageCode, cefrLevel, durationMs, status, failureReason, run,
                licenseType, licenseNote, audioKey, newCover, syncGranularity, lines, version, createdAt, publishedAt);
    }

    /**
     * Other lyrics or other times. A line whose text stays is still the same line, also at another place: it keeps
     * its id, which learners' saved words point at, and its translation.
     */
    public Song withLyrics(List<SongLine> newLines) {
        requireStatus(SongStatus.PROCESSING); // the words belong to the old text until they are analysed again
        Map<String, Deque<SongLine>> known = new HashMap<>();
        lines.forEach(line -> known.computeIfAbsent(line.rawText(), text -> new ArrayDeque<>()).add(line));
        return withLines(newLines.stream().map(line -> {
            Deque<SongLine> same = known.get(line.rawText());
            return same == null || same.isEmpty() ? line : same.poll().movedTo(line);
        }).toList());
    }

    public boolean hasLine(UUID lineId) {
        return lines.stream().anyMatch(line -> lineId.equals(line.id()));
    }

    public Song withTranslation(UUID lineId, String translation) {
        return withLines(lines.stream().map(line -> {
            if (!lineId.equals(line.id())) {
                return line;
            }
            if (line.instrumental()) {
                throw new IllegalStateException("This line has no text to translate");
            }
            return line.withTranslation(translation);
        }).toList());
    }

    private Song withLines(List<SongLine> newLines) {
        return new Song(id, slug, title, artistId, languageCode, cefrLevel, durationMs, status, failureReason, run,
                licenseType, licenseNote, audioKey, cover, syncGranularity, newLines, version, createdAt, publishedAt);
    }

    private Song withStatus(SongStatus newStatus, String newFailureReason, AnalysisRun newRun, Instant newPublishedAt) {
        return new Song(id, slug, title, artistId, languageCode, cefrLevel, durationMs, newStatus,
                newFailureReason, newRun, licenseType, licenseNote, audioKey, cover, syncGranularity,
                lines, version, createdAt, newPublishedAt);
    }

    private void requireStatus(SongStatus... allowed) {
        if (!Arrays.asList(allowed).contains(status)) {
            throw new IllegalStateException(
                    "Not allowed while the song is " + status + " (needs " + Arrays.toString(allowed) + ")");
        }
    }

    private static void checkLines(List<SongLine> lines, int durationMs) {
        for (int i = 0; i < lines.size(); i++) {
            SongLine line = lines.get(i);
            require(line.lineIndex() == i, "Line index " + line.lineIndex() + " at position " + i);
            require(line.endMs() <= durationMs, "Line " + i + " ends after the track ends");
            if (i > 0) {
                require(line.startMs() > lines.get(i - 1).startMs(),
                        "Line " + i + " must start after line " + (i - 1));
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
