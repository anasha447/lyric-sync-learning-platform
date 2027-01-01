package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper.SongMapper;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.ArtistJpaRepository;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.SongJpaRepository;
import de.anashabib.lyricsync.catalog.application.port.in.dto.LibraryFilter;
import de.anashabib.lyricsync.catalog.application.port.in.dto.PublishedSong;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.PublishedSongQueryPort;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PublishedSongQueryAdapter implements PublishedSongQueryPort {

    private final SongJpaRepository songs;
    private final ArtistJpaRepository artists;
    private final SongMapper mapper;
    private final JdbcClient jdbc;

    // the address of a category that doesn't exist finds nothing
    private static final String MATCHING = """
            FROM catalog.song s JOIN catalog.artist a ON a.id = s.artist_id
            LEFT JOIN unnest(:scored::uuid[], :scores::bigint[]) AS counted (song_id, score) ON counted.song_id = s.id
            WHERE s.status = 'PUBLISHED'
              AND (:level::text IS NULL OR s.cefr_level = :level)
              AND (:category::text IS NULL OR EXISTS (
                    SELECT 1 FROM catalog.song_category sc JOIN catalog.category c ON c.id = sc.category_id
                    WHERE sc.song_id = s.id AND c.slug = :category))
            """;

    @Override
    @Transactional(readOnly = true)
    public SongPage<SongSummary> findPublished(LibraryFilter filter, Map<UUID, Long> scores, int page, int size) {
        List<SongSummary> songs = asking(filter, scores,
                "SELECT s.id, s.slug, s.title, a.name AS artist, s.cefr_level, s.duration_ms, s.cover_key, " + SongSummaryRows.CATEGORIES + " " + MATCHING
                        + orderOf(filter) + " LIMIT :size OFFSET :skip")
                .param("size", size).param("skip", (long) page * size)
                .query(SongSummaryRows::read).list();
        long total = asking(filter, scores, "SELECT count(*) " + MATCHING).query(Long.class).single();
        return new SongPage<>(songs, page, size, total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findFirst(LibraryFilter filter, Map<UUID, Long> scores, Set<UUID> without) {
        return asking(filter, scores, "SELECT s.id " + MATCHING + "AND s.id <> ALL (:without::uuid[]) " + orderOf(filter) + " LIMIT 1")
                .param("without", without.toArray(UUID[]::new)).query(UUID.class).optional();
    }

    private static String orderOf(LibraryFilter filter) {
        String first = switch (filter.order()) {
            case LATEST -> "";
            case SHORTEST -> "s.duration_ms, ";
            case MOST_LISTENED, MOST_FAVOURITED -> "counted.score DESC NULLS LAST, ";
        };
        return "ORDER BY " + first + "s.first_published_at DESC NULLS LAST, s.title, s.slug";
    }

    private JdbcClient.StatementSpec asking(LibraryFilter filter, Map<UUID, Long> scores, String sql) {
        List<Map.Entry<UUID, Long>> counted = List.copyOf(scores.entrySet());
        return jdbc.sql(sql)
                .param("level", filter.level() == null ? null : filter.level().name(), Types.VARCHAR)
                .param("category", filter.category() == null ? null : filter.category().value(), Types.VARCHAR)
                .param("scored", counted.stream().map(Map.Entry::getKey).toArray(UUID[]::new))
                .param("scores", counted.stream().map(Map.Entry::getValue).toArray(Long[]::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedSong> findPublishedBySlug(Slug slug) {
        return songs.findBySlugAndStatus(slug.value(), SongStatus.PUBLISHED)
                .map(entity -> new PublishedSong(
                        mapper.toDomain(entity),
                        artists.findById(entity.getArtistId()).orElseThrow().getName()));
    }
}
