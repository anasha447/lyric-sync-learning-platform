package de.anashabib.lyricsync.catalog.application.usecase;

import de.anashabib.lyricsync.catalog.SongPublished;
import de.anashabib.lyricsync.catalog.SongUnpublished;
import de.anashabib.lyricsync.catalog.application.port.in.ManageSongUseCase;
import de.anashabib.lyricsync.catalog.application.port.out.ArtistRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.application.port.out.TokenRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.AnalysisRun;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Each change and the event that reports it are saved together, or not at all. */
@Component
@RequiredArgsConstructor
public class ManageSongService implements ManageSongUseCase {

    private final SongRepositoryPort songs;
    private final ArtistRepositoryPort artists;
    private final TokenRepositoryPort tokens;
    private final ApplicationEventPublisher events;
    private final LyricsCheckService lyricsCheck;

    @Override
    public Optional<Song> find(UUID id) {
        return songs.findById(id);
    }

    @Override
    public String artistOf(Song song) {
        return artists.findById(song.artistId()).orElseThrow().name();
    }

    @Override
    public List<String> wordsWithoutMeaning(Song song) {
        return tokens.unmatchedWords(song.id());
    }

    @Override
    @Transactional
    public Optional<Song> analyze(UUID id) {
        return change(id, song -> lyricsCheck.corrected(song.submitForAnalysis(AnalysisRun.startingAt(Instant.now()))), AnalysisRequest::of);
    }

    @Override
    @Transactional
    public Optional<Song> publish(UUID id) {
        return change(id, song -> {
            if (lyricsCheck.hasWaitingCorrections(song)) {
                throw new IllegalStateException("Analyse the song again: accepted corrections aren't in the lyrics yet");
            }
            return song.publish(Instant.now(), tokens.unmatchedWords(id));
        }, song -> new SongPublished(song.id(), song.slug().value()));
    }

    @Override
    @Transactional
    public Optional<Song> unpublish(UUID id) {
        return change(id, Song::unpublish, song -> new SongUnpublished(song.id(), song.slug().value()));
    }

    private Optional<Song> change(UUID id, UnaryOperator<Song> step, Function<Song, Object> news) {
        return songs.findById(id).map(song -> {
            Song changed = songs.save(step.apply(song));
            events.publishEvent(news.apply(changed));
            return changed;
        });
    }
}
