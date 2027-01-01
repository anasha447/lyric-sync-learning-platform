package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongCorrected;
import de.anashabib.lyricsync.catalog.application.port.in.EditSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongOrder;
import de.anashabib.lyricsync.catalog.application.port.in.dto.AdminSongSummary;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongCorrection;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.MediaStoragePort;
import de.anashabib.lyricsync.catalog.application.port.out.SongOverviewPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.lrc.LrcReader;
import de.anashabib.lyricsync.catalog.domain.model.AnalysisRun;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.Cover;
import de.anashabib.lyricsync.catalog.domain.model.CoverKey;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.CoverType;
import de.anashabib.lyricsync.catalog.domain.model.enums.LicenseType;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import de.anashabib.lyricsync.catalog.domain.validation.SongRejectedException;
import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Each change and the event that reports it are saved together, or not at all. */
@Slf4j
@Component
@RequiredArgsConstructor
class EditSongService implements EditSongUseCase {

    private static final int PAGE_SIZE = 50;
    private static final int MAX_COVER_BYTES = 2 * 1024 * 1024;

    private final SongRepositoryPort songs;
    private final SongOverviewPort overview;
    private final ArtistRepositoryPort artists;
    private final MediaStoragePort storage;
    private final LrcReader lrcReader;
    private final TransactionOperations transaction;
    private final ApplicationEventPublisher events;

    @Override
    public SongPage<AdminSongSummary> list(int page, AdminSongOrder order) {
        return overview.findAll(order, page, PAGE_SIZE);
    }

    @Override
    public Optional<Song> correct(UUID id, SongCorrection correction) {
        List<ValidationError> errors = new ArrayList<>();
        CefrLevel level = parse(correction.level(), CefrLevel::fromCode, errors);
        LicenseType license = parse(correction.licenseType(), LicenseType::fromDbValue, errors);
        requireNotBlank(correction.title(), "Title is required", errors);
        requireNotBlank(correction.artistName(), "Artist is required", errors);
        requireNotBlank(correction.licenseNote(), "License note is required: source URL, attribution or permission", errors);
        rejectIfAny(errors);
        return change(id, song -> song.corrected(correction.title(),
                correction.artistName() == null ? null : artistNamed(correction.artistName()).id(),
                level, license, correction.licenseNote()));
    }

    // names are unique ignoring case, so "Kraftwerk" for the stored "kraftwerk" is a better spelling, not a new artist
    private Artist artistNamed(String name) {
        Artist wanted = new Artist(null, name);
        return artists.findByNameIgnoringCase(wanted.name())
                .map(known -> known.name().equals(wanted.name()) ? known : artists.save(new Artist(known.id(), wanted.name())))
                .orElseGet(() -> artists.save(wanted));
    }

    @Override
    public Optional<Song> replaceLyrics(UUID id, byte[] lrcFile, String lrcText) {
        return transaction.execute(status -> songs.findById(id).map(song -> {
            List<ValidationError> errors = new ArrayList<>();
            List<SongLine> lines = Lyrics.read(lrcReader, lrcFile, lrcText, song.durationMs(), errors);
            rejectIfAny(errors);
            Song changed = songs.save(song.submitForAnalysis(AnalysisRun.startingAt(Instant.now())).withLyrics(lines));
            events.publishEvent(AnalysisRequest.of(changed));
            return changed;
        }));
    }

    @Override
    public Optional<Song> translate(UUID id, UUID lineId, String translation) {
        return songs.findById(id).filter(song -> song.hasLine(lineId))
                .flatMap(found -> change(id, song -> song.withTranslation(lineId, translation.strip())));
    }

    @Override
    public Optional<Song> setCover(UUID id, byte[] image, String note) {
        Optional<Song> before = songs.findById(id);
        if (before.isEmpty()) {
            return before;
        }
        CoverKey key = CoverKey.of(image, typeOf(image));
        // like the audio: the file first and outside the transaction, and away again if the song can't be saved
        boolean storedNow = storage.store(key, image);
        try {
            Optional<Song> changed = change(id, song -> song.withCover(new Cover(key, note)));
            removeUnused(before.get().cover());
            return changed;
        } catch (RuntimeException e) {
            if (storedNow) {
                removeUnused(new Cover(key, null));
            }
            throw e;
        }
    }

    @Override
    public Optional<Song> removeCover(UUID id) {
        Optional<Song> before = songs.findById(id);
        Optional<Song> changed = change(id, song -> song.withCover(null));
        before.ifPresent(song -> removeUnused(song.cover()));
        return changed;
    }

    private static CoverType typeOf(byte[] image) {
        if (image.length > MAX_COVER_BYTES) {
            throw new SongRejectedException(List.of(ValidationError.fileLevel("The cover is larger than 2 MB")));
        }
        return CoverType.of(image).orElseThrow(() -> new SongRejectedException(
                List.of(ValidationError.fileLevel("The cover is not a JPEG, PNG or WebP picture"))));
    }

    /** Two songs can share a picture. A file that can't be removed now does no harm, nothing points at it. */
    private void removeUnused(Cover cover) {
        if (cover == null) {
            return;
        }
        try {
            if (!songs.isCoverUsed(cover.key())) {
                storage.delete(cover.key());
            }
        } catch (RuntimeException e) {
            log.warn("The unused cover {} is still in the storage", cover.key().value(), e);
        }
    }

    private Optional<Song> change(UUID id, UnaryOperator<Song> step) {
        return transaction.execute(status -> songs.findById(id).map(song -> {
            Song changed = songs.save(step.apply(song));
            if (changed.status() == SongStatus.PUBLISHED) {
                events.publishEvent(new SongCorrected(changed.id(), changed.slug().value()));
            }
            return changed;
        }));
    }

    private static <T> T parse(String value, Function<String, T> parser, List<ValidationError> errors) {
        try {
            return value == null ? null : parser.apply(value);
        } catch (IllegalArgumentException e) {
            errors.add(ValidationError.fileLevel(e.getMessage()));
            return null;
        }
    }

    private static void requireNotBlank(String value, String message, List<ValidationError> errors) {
        if (value != null && value.isBlank()) {
            errors.add(ValidationError.fileLevel(message));
        }
    }

    private static void rejectIfAny(List<ValidationError> errors) {
        if (!errors.isEmpty()) {
            throw new SongRejectedException(errors);
        }
    }
}
