package de.anashabib.lyricsync.catalog.adapter.out.persistence.repository;

import de.anashabib.lyricsync.catalog.adapter.out.persistence.entity.SongEntity;
import de.anashabib.lyricsync.catalog.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.catalog.domain.model.enums.SongStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface SongJpaRepository extends JpaRepository<SongEntity, UUID> {
    boolean existsBySlug(String slug);

    boolean existsByCoverKey(String coverKey);

    Optional<SongEntity> findBySlugAndStatus(String slug, SongStatus status);

    @Query("select s.id from SongEntity s where s.id in :ids and s.status = :status")
    Set<UUID> findIdsAmong(@Param("ids") Collection<UUID> ids, @Param("status") SongStatus status);

    @Query("select s.id, s.cefrLevel from SongEntity s where s.id in :ids and s.status = :status")
    List<Object[]> findLevelsAmong(@Param("ids") Collection<UUID> ids, @Param("status") SongStatus status);

    @Query("""
            select new de.anashabib.lyricsync.catalog.adapter.out.persistence.repository.PublishedSongRow(s.id, s.slug, s.title, a.name, s.cefrLevel, s.durationMs, s.coverKey)
            from SongEntity s join ArtistEntity a on a.id = s.artistId
            where s.id in :ids and s.status = :status
            """)
    List<PublishedSongRow> findCardsAmong(@Param("ids") Collection<UUID> ids, @Param("status") SongStatus status);

    @Query("select s.cefrLevel, count(s) from SongEntity s where s.status = :status group by s.cefrLevel")
    List<Object[]> countPerLevel(@Param("status") SongStatus status);

    @Query("select s.id from SongEntity s where s.analysisStartedAt < :limit order by s.analysisStartedAt")
    List<UUID> findAnalysisStartedBefore(@Param("limit") Instant limit);

    // only the first time: a song that was offline isn't new again
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE catalog.song SET first_published_at = published_at WHERE id = :id AND first_published_at IS NULL", nativeQuery = true)
    void rememberFirstPublishing(@Param("id") UUID id);
}
