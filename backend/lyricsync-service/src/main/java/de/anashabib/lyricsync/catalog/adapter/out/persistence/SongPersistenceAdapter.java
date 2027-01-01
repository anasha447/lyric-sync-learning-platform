package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.SongMapper;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.SongJpaRepository;
import de.anashabib.lyricsync.catalog.application.port.out.SongRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.CoverKey;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SongPersistenceAdapter implements SongRepositoryPort {

    private final SongJpaRepository jpaRepository;
    private final SongMapper mapper;

    @Override
    @Transactional
    public Song save(Song song) {
        Song saved = mapper.toDomain(jpaRepository.save(mapper.toEntity(song)));
        if (saved.publishedAt() != null) {
            jpaRepository.rememberFirstPublishing(saved.id());
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Song> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findAnalysisStartedBefore(Instant limit) {
        return jpaRepository.findAnalysisStartedBefore(limit);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlug(Slug slug) {
        return jpaRepository.existsBySlug(slug.value());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCoverUsed(CoverKey key) {
        return jpaRepository.existsByCoverKey(key.value());
    }
}