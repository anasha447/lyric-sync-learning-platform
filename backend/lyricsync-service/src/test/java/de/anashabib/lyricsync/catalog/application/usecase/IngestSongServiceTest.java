package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongIngested;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestResult;
import de.anashabib.lyricsync.catalog.application.port.in.dto.IngestSongCommand;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.MediaStoragePort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageException;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageUnavailableException;
import de.anashabib.lyricsync.catalog.domain.lrc.LrcReader;
import de.anashabib.lyricsync.catalog.domain.model.Artist;
import de.anashabib.lyricsync.catalog.domain.model.AudioKey;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import de.anashabib.lyricsync.catalog.domain.validation.AudioValidator;
import de.anashabib.lyricsync.catalog.domain.validation.ValidationError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionOperations;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IngestSongServiceTest {

    private static final byte[] MP3 = "ID3 and then the audio".getBytes();

    @Mock MediaStoragePort mediaStoragePort;
    @Mock ArtistRepositoryPort artistRepositoryPort;
    @Mock SongRepositoryPort songRepositoryPort;
    @Mock ApplicationEventPublisher events;
    @Mock LyricsCheckService lyricsCheck;

    private IngestSongService useCase;

    @BeforeEach
    void setUp() {
        useCase = new IngestSongService(
                new LrcReader(), new AudioValidator(), // real — pure, already tested
                mediaStoragePort, artistRepositoryPort, songRepositoryPort,  // mocked — I/O boundaries
                TransactionOperations.withoutTransaction(),                  // the real one is tested end to end
                events, lyricsCheck
        );
    }

    @Test
    void savesAValidSongAndReturnsSuccess() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional")).thenReturn(Optional.empty());
        when(artistRepositoryPort.save(any())).thenAnswer(inv ->
                new Artist(UUID.randomUUID(), inv.<Artist>getArgument(0).name()));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        IngestResult result = useCase.ingest(validCommand("Traditional"));

        assertThat(result).isInstanceOf(IngestResult.Success.class);
        Song saved = ((IngestResult.Success) result).song();
        assertThat(saved.status()).isEqualTo(SongStatus.PROCESSING);
        verify(events).publishEvent(new SongIngested(saved.id(), saved.run().id(), List.of(new SongIngested.Line(0, saved.lines().getFirst().rawText()))));
        assertThat(saved.slug()).isEqualTo(new Slug("test-song"));
        assertThat(saved.cefrLevel()).isEqualTo(CefrLevel.A2);
        assertThat(saved.licenseNote()).isEqualTo("Public domain, Wikisource");
        assertThat(saved.lines()).hasSize(1);
    }

    @Test
    void withAnAiTheSongWaitsUntilItsLyricsAreChecked() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(lyricsCheck.isSetUp()).thenReturn(true);

        Song saved = ((IngestResult.Success) useCase.ingest(validCommand("Traditional"))).song();

        assertThat(saved.status()).isEqualTo(SongStatus.DRAFT);
        verify(lyricsCheck).startFor(saved);
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void storesTheAudioUnderItsContentHash() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));
        IngestSongCommand command = validCommand("Traditional");

        Song saved = ((IngestResult.Success) useCase.ingest(command)).song();

        AudioKey expected = AudioKey.ofMp3(command.audioBytes());
        verify(mediaStoragePort).store(expected, command.audioBytes());
        assertThat(saved.audioKey()).isEqualTo(expected);
    }

    @Test
    void reusesAnExistingArtistInsteadOfCreatingADuplicate() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        useCase.ingest(validCommand("Traditional"));

        verify(artistRepositoryPort, never()).save(any());
    }

    @Test
    void looksUpTheArtistWithoutSurroundingSpaces() {
        when(artistRepositoryPort.findByNameIgnoringCase("Kraftwerk"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Kraftwerk")));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        useCase.ingest(validCommand("  Kraftwerk "));

        verify(artistRepositoryPort, never()).save(any());
    }

    @Test
    void blankArtistIsAValidationFailureNotACrash() {
        IngestResult result = useCase.ingest(validCommand("   "));

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void returnsValidationFailureWithoutTouchingStorageOrDatabase() {
        IngestSongCommand command = new IngestSongCommand(
                MP3, "song.mp3",
                "[99:00.00]Way past the end".getBytes(StandardCharsets.UTF_8), null,
                "Test", "Artist", "A2", "public_domain", "Public domain, Wikisource", 10_000 // 10s track, line at 99 minutes
        );

        IngestResult result = useCase.ingest(command);

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void nonNumericOffsetIsAValidationFailureNotACrash() {
        IngestSongCommand command = new IngestSongCommand(
                MP3, "song.mp3",
                "[offset:abc]\n[00:10.00]Line".getBytes(StandardCharsets.UTF_8), null,
                "Test", "Artist", "A2", "public_domain", "Public domain, Wikisource", 20_000
        );

        IngestResult result = useCase.ingest(command);

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void rejectsRequestWithNeitherLrcFileNorPastedText() {
        IngestSongCommand command = new IngestSongCommand(
                MP3, "song.mp3", null, null,
                "Test", "Artist", "A2", "public_domain", "Public domain, Wikisource", 10_000
        );

        IngestResult result = useCase.ingest(command);

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void reportsUnreadableLyricsTogetherWithTheOtherMistakes() {
        IngestSongCommand command = new IngestSongCommand(
                MP3, "song.mp3", null, "[00:10.00]" + "x".repeat(600),
                " ", "Artist", "A2", "public_domain", "Public domain, Wikisource", 20_000
        );

        IngestResult result = useCase.ingest(command);

        assertThat(((IngestResult.ValidationFailure) result).errors())
                .extracting(ValidationError::message)
                .containsExactly("Line 1 of the lyrics has 610 characters; at most 500 are allowed", "Title is required");
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void rejectsUnknownLicenseType() {
        IngestSongCommand command = new IngestSongCommand(
                MP3, "song.mp3",
                "[00:10.00]Line".getBytes(StandardCharsets.UTF_8), null,
                "Test", "Artist", "A2", "stolen", "Found it online", 20_000
        );

        assertThat(useCase.ingest(command)).isInstanceOf(IngestResult.ValidationFailure.class);
    }

    @Test
    void takesTheNextFreeSlugWhenTheTitleIsTaken() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(songRepositoryPort.existsBySlug(new Slug("test-song"))).thenReturn(true);
        when(songRepositoryPort.existsBySlug(new Slug("test-song-2"))).thenReturn(true);
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Song saved = ((IngestResult.Success) useCase.ingest(validCommand("Traditional"))).song();

        assertThat(saved.slug()).isEqualTo(new Slug("test-song-3"));
    }

    @Test
    void levelIsOptionalAtUpload() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(songRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        IngestResult result = useCase.ingest(command("Test Song", "", "Public domain, Wikisource", 20_000));

        assertThat(((IngestResult.Success) result).song().cefrLevel()).isNull();
    }

    @Test
    void reportsEveryMissingOrWrongFieldAtOnce() {
        IngestResult result = useCase.ingest(command(" ", "C2", "", 20_000));

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        assertThat(((IngestResult.ValidationFailure) result).errors())
                .extracting(ValidationError::message)
                .anyMatch(m -> m.contains("Title is required"))
                .anyMatch(m -> m.contains("expected A1, A2, B1 or B2"))
                .anyMatch(m -> m.contains("License note is required"));
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void zeroDurationIsAValidationFailureNotACrash() {
        IngestResult result = useCase.ingest(command("Test Song", "A2", "CC0", 0));

        assertThat(result).isInstanceOf(IngestResult.ValidationFailure.class);
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    private IngestSongCommand validCommand(String artistName) {
        return new IngestSongCommand(
                MP3, "song.mp3",
                "[00:10.00]Line".getBytes(StandardCharsets.UTF_8), null,
                "Test Song", artistName, "A2", "public_domain", "Public domain, Wikisource", 20_000
        );
    }

    private IngestSongCommand command(String title, String level, String licenseNote, int durationMs) {
        return new IngestSongCommand(
                MP3, "song.mp3",
                "[00:00.00]Line".getBytes(StandardCharsets.UTF_8), null,
                title, "Traditional", level, "public_domain", licenseNote, durationMs
        );
    }

    @Test
    void rejectsAudioThatIsNotAnMp3AlongWithTheOtherProblems() {
        IngestSongCommand command = new IngestSongCommand(
                "RIFF....WAVE".getBytes(), "song.mp3", null, null,
                "Test", "Artist", "A2", "public_domain", "Public domain, Wikisource", 20_000
        );

        IngestResult result = useCase.ingest(command);

        assertThat(((IngestResult.ValidationFailure) result).errors())
                .extracting(ValidationError::message)
                .containsExactly("The audio file is not an MP3", "Either an .lrc file or pasted .lrc text is required");
        verifyNoInteractions(mediaStoragePort, songRepositoryPort);
    }

    @Test
    void savesNothingWhenTheMediaStorageIsDown() {
        when(mediaStoragePort.store(any(), any())).thenThrow(new MediaStorageUnavailableException("R2 is down", null));

        assertThatThrownBy(() -> useCase.ingest(validCommand("Traditional")))
                .isInstanceOf(MediaStorageUnavailableException.class);

        verifyNoInteractions(songRepositoryPort, artistRepositoryPort);
    }

    @Test
    void triesOnceMoreWhenAnotherUploadTookTheSlugAtTheSameMoment() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(mediaStoragePort.store(any(), any())).thenReturn(true);
        // free at the first look; then the other upload is saved, and the second look sees it
        when(songRepositoryPort.existsBySlug(any())).thenReturn(false, true, false);
        when(songRepositoryPort.save(any()))
                .thenThrow(new DataIntegrityViolationException("song_slug_unique"))
                .thenAnswer(inv -> inv.getArgument(0));

        Song saved = ((IngestResult.Success) useCase.ingest(validCommand("Traditional"))).song();

        assertThat(saved.slug()).isEqualTo(new Slug("test-song-2"));
        verify(mediaStoragePort, never()).delete(any()); // the saved song needs it
    }

    @Test
    void givesUpAfterTheSecondCollisionAndCleansUp() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(mediaStoragePort.store(any(), any())).thenReturn(true);
        when(songRepositoryPort.save(any())).thenThrow(new DataIntegrityViolationException("song_slug_unique"));
        IngestSongCommand command = validCommand("Traditional");

        assertThatThrownBy(() -> useCase.ingest(command)).isInstanceOf(DataIntegrityViolationException.class);

        verify(songRepositoryPort, times(2)).save(any());
        verify(mediaStoragePort).delete(AudioKey.ofMp3(command.audioBytes()));
    }

    @Test
    void deletesTheAudioItStoredWhenSavingTheSongFails() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(mediaStoragePort.store(any(), any())).thenReturn(true);
        RuntimeException databaseSaysNo = new RuntimeException("duplicate key value violates unique constraint");
        when(songRepositoryPort.save(any())).thenThrow(databaseSaysNo);
        IngestSongCommand command = validCommand("Traditional");

        assertThatThrownBy(() -> useCase.ingest(command)).isSameAs(databaseSaysNo);

        verify(mediaStoragePort).delete(AudioKey.ofMp3(command.audioBytes()));
    }

    @Test
    void keepsAudioThatWasAlreadyThereBecauseAnotherSongMayUseIt() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(mediaStoragePort.store(any(), any())).thenReturn(false); // same file uploaded before
        when(songRepositoryPort.save(any())).thenThrow(new RuntimeException("boom"));

        assertThatThrownBy(() -> useCase.ingest(validCommand("Traditional"))).hasMessage("boom");

        verify(mediaStoragePort, never()).delete(any());
    }

    @Test
    void aFailedCleanUpDoesNotHideWhyTheSaveFailed() {
        when(artistRepositoryPort.findByNameIgnoringCase("Traditional"))
                .thenReturn(Optional.of(new Artist(UUID.randomUUID(), "Traditional")));
        when(mediaStoragePort.store(any(), any())).thenReturn(true);
        when(songRepositoryPort.save(any())).thenThrow(new RuntimeException("boom"));
        doThrow(new MediaStorageException("disk gone", null)).when(mediaStoragePort).delete(any());

        assertThatThrownBy(() -> useCase.ingest(validCommand("Traditional")))
                .hasMessage("boom")
                .satisfies(e -> assertThat(e.getSuppressed()).singleElement()
                        .extracting(Throwable::getMessage).isEqualTo("disk gone"));
    }
}
