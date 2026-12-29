package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.application.port.in.IngestResult;
import de.anashabib.lyricsync.catalog.application.port.in.IngestSongCommand;
import de.anashabib.lyricsync.catalog.application.port.in.IngestSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.AudioStoragePort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.encoding.LrcTextDecoder;
import de.anashabib.lyricsync.catalog.domain.encoding.UndecodableTextException;
import de.anashabib.lyricsync.catalog.domain.model.*;
import de.anashabib.lyricsync.catalog.domain.parser.LrcParser;
import de.anashabib.lyricsync.catalog.domain.validation.AudioValidator;
import de.anashabib.lyricsync.catalog.domain.validation.LrcValidator;
import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
public class IngestSongService implements IngestSongUseCase {

    private final LrcTextDecoder lrcTextDecoder;
    private final LrcParser lrcParser;
    private final LrcValidator lrcValidator;
    private final AudioValidator audioValidator;
    private final AudioStoragePort audioStoragePort;
    private final ArtistRepositoryPort artistRepositoryPort;
    private final SongRepositoryPort songRepositoryPort;
    private final TransactionOperations transaction; // a TransactionTemplate in the running app
    private final ApplicationEventPublisher events;

    @Override
    public IngestResult ingest(IngestSongCommand command) {
        List<ValidationError> errors = new ArrayList<>(audioValidator.validate(command.audioBytes()));

        if (command.lrcBytes() == null && isBlank(command.lrcText())) {
            errors.add(ValidationError.fileLevel("Either an .lrc file or pasted .lrc text is required"));
            return new IngestResult.ValidationFailure(errors);
        }

        String lrcContent = resolveLrcContent(command, errors);
        if (lrcContent == null) {
            return new IngestResult.ValidationFailure(errors); // decoding failed — nothing further to check
        }

        Duration duration = Duration.ofMillis(command.durationMs());
        if (command.durationMs() <= 0) {
            errors.add(ValidationError.fileLevel("Duration must be positive"));
        }
        ParsedLrc parsed = lrcParser.parse(lrcContent, duration);
        errors.addAll(lrcValidator.validate(parsed, duration));

        LicenseType licenseType = parseLicenseType(command.licenseType(), errors);
        CefrLevel level = parseLevel(command.cefrLevel(), errors);
        requireText(command.title(), "Title is required", errors);
        requireText(command.artistName(), "Artist is required", errors);
        requireText(command.licenseNote(), "License note is required: source URL, attribution or permission", errors);

        if (!errors.isEmpty()) {
            return new IngestResult.ValidationFailure(errors); // nothing saved — audio, artist, song, none of it
        }

        // The file goes first and outside the transaction: no slow I/O while holding database locks.
        // The artist and the song are then saved together, or not at all.
        AudioKey audioKey = AudioKey.ofMp3(command.audioBytes());
        boolean storedNow = audioStoragePort.store(audioKey, command.audioBytes());
        try {
            return new IngestResult.Success(saveOrTryOnceMore(() -> {
                UUID artistId = resolveArtist(command.artistName()).id();
                Song song = Song.draft(
                        uniqueSlugFor(command.title()), command.title().strip(), artistId, level,
                        command.durationMs(), licenseType, command.licenseNote().strip(), audioKey,
                        toSongLines(parsed)).submitForAnalysis();
                Song stored = songRepositoryPort.save(song);
                // stored in the outbox by this same transaction: no song without its message, and no message without its song
                events.publishEvent(SongAnalysisService.ingested(stored));
                return stored;
            }));
        } catch (RuntimeException e) {
            // Nothing in the database points at the file now. Remove it, but only if this upload wrote it:
            // with content-hash names, a file that was already there belongs to another song.
            if (storedNow) {
                deleteAudioQuietly(audioKey, e);
            }
            throw e;
        }
    }

    // Two uploads at the same instant can both see a new artist or title as free, and the unique index
    // stops the second one. A new transaction sees what the first one saved.
    private Song saveOrTryOnceMore(Supplier<Song> save) {
        try {
            return transaction.execute(status -> save.get());
        } catch (DataIntegrityViolationException collision) {
            return transaction.execute(status -> save.get());
        }
    }

    // if the clean-up fails too, the original error is still the one worth reporting
    private void deleteAudioQuietly(AudioKey audioKey, RuntimeException original) {
        try {
            audioStoragePort.delete(audioKey);
        } catch (RuntimeException cleanupFailure) {
            original.addSuppressed(cleanupFailure);
        }
    }

    private String resolveLrcContent(IngestSongCommand command, List<ValidationError> errors) {
        if (command.lrcBytes() != null) {
            try {
                return lrcTextDecoder.decode(command.lrcBytes()).content();
            } catch (UndecodableTextException e) {
                errors.add(ValidationError.fileLevel("Could not read .lrc file: " + e.getMessage()));
                return null;
            }
        }
        return command.lrcText(); // already a String from a form field — no decoding needed
    }

    private LicenseType parseLicenseType(String raw, List<ValidationError> errors) {
        try {
            return LicenseType.fromDbValue(raw);
        } catch (IllegalArgumentException e) {
            errors.add(ValidationError.fileLevel(e.getMessage()));
            return null;
        }
    }

    // optional at upload, required for publishing
    private CefrLevel parseLevel(String raw, List<ValidationError> errors) {
        if (isBlank(raw)) {
            return null;
        }
        try {
            return CefrLevel.fromCode(raw);
        } catch (IllegalArgumentException e) {
            errors.add(ValidationError.fileLevel(e.getMessage()));
            return null;
        }
    }

    private Artist resolveArtist(String artistName) {
        // "kraftwerk" finds the existing "Kraftwerk" instead of creating a second artist
        return artistRepositoryPort.findByNameIgnoringCase(artistName.strip())
                .orElseGet(() -> artistRepositoryPort.save(new Artist(null, artistName)));
    }

    // "das-model", then "das-model-2", "das-model-3" … The unique index stays the real guard.
    private Slug uniqueSlugFor(String title) {
        Slug base = Slug.fromTitle(title);
        Slug candidate = base;
        for (int number = 2; songRepositoryPort.existsBySlug(candidate); number++) {
            candidate = base.withNumber(number);
        }
        return candidate;
    }

    private List<SongLine> toSongLines(ParsedLrc parsed) {
        return IntStream.range(0, parsed.lines().size())
                .mapToObj(i -> {
                    LrcLine line = parsed.lines().get(i);
                    return new SongLine(null, i, line.text(), line.startMs(), line.endMs(),
                            line.instrumental(), null, null); // the translation comes with the analysis
                })
                .toList();
    }

    private void requireText(String value, String message, List<ValidationError> errors) {
        if (isBlank(value)) {
            errors.add(ValidationError.fileLevel(message));
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
