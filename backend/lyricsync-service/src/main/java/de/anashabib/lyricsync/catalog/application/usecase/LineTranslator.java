package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TranslationPort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.TranslationException;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.joining;

/**
 * Gives every line its English translation, once. What is translated already stays, so analysing a song
 * again costs nothing and an admin's edits survive.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class LineTranslator {

    private final SongRepositoryPort songs;
    private final TranslationPort translations;

    /** Call it outside a transaction: it waits for another service. */
    void translate(Song song) {
        List<String> missing = song.lines().stream()
                .filter(SongLine::needsTranslation)
                .map(SongLine::rawText)
                .distinct() // a chorus is paid for once
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        try {
            List<String> english = translations.translate(missing, textOf(song));
            Map<String, String> byLine = new HashMap<>();
            for (int i = 0; i < missing.size(); i++) {
                byLine.put(missing.get(i), english.get(i));
            }
            songs.save(song.withTranslations(byLine));
            log.info("Translated {} lines of song {}", missing.size(), song.slug().value());
        } catch (TranslationException e) {
            // a song without translations can still be reviewed
            log.warn("Song {} has no translations for {} lines: {}", song.slug().value(), missing.size(), e.getMessage());
        }
    }

    private static String textOf(Song song) {
        return song.lines().stream()
                .filter(line -> !line.instrumental())
                .map(SongLine::rawText)
                .collect(joining("\n"));
    }
}
