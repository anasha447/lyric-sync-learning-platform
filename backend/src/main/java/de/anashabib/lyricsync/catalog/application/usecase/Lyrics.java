package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.domain.lrc.LrcLine;
import de.anashabib.lyricsync.catalog.domain.lrc.LrcReader;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

/** Lyrics as an admin sends them: a file, or the same text pasted. */
final class Lyrics {

    private Lyrics() {
    }

    /** @return the lines; what is wrong with them is added to the errors */
    static List<SongLine> read(LrcReader reader, byte[] file, String text, int durationMs, List<ValidationError> errors) {
        if (file == null && (text == null || text.isBlank())) {
            errors.add(ValidationError.fileLevel("Either an .lrc file or pasted .lrc text is required"));
            return List.of();
        }
        Duration duration = Duration.ofMillis(durationMs);
        LrcReader.Result lyrics = file != null ? reader.read(file, duration) : reader.read(text, duration);
        errors.addAll(lyrics.errors());
        // a broken line may have times that a SongLine refuses, and nothing is saved anyway
        return errors.isEmpty() ? toSongLines(lyrics.lines()) : List.of();
    }

    private static List<SongLine> toSongLines(List<LrcLine> lines) {
        return IntStream.range(0, lines.size())
                .mapToObj(i -> {
                    LrcLine line = lines.get(i);
                    return new SongLine(null, i, line.text(), line.startMs(), line.endMs(),
                            line.instrumental(), null, null); // the translation comes with the analysis
                })
                .toList();
    }
}
