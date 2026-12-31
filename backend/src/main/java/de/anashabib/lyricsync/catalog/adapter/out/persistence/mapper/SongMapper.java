package de.anashabib.lyricsync.catalog.adapter.out.persistence.mapper;

import de.anashabib.lyricsync.catalog.adapter.out.persistence.entity.SongEntity;
import de.anashabib.lyricsync.catalog.adapter.out.persistence.entity.SongLineEntity;
import de.anashabib.lyricsync.catalog.domain.model.AnalysisRun;
import de.anashabib.lyricsync.catalog.domain.model.AudioKey;
import de.anashabib.lyricsync.catalog.domain.model.Cover;
import de.anashabib.lyricsync.catalog.domain.model.CoverKey;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import de.anashabib.lyricsync.catalog.domain.model.Song;
import de.anashabib.lyricsync.catalog.domain.model.SongLine;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SongMapper {

    public SongEntity toEntity(Song song) {
        SongEntity entity = new SongEntity();
        entity.setId(song.id());
        entity.setSlug(song.slug().value());
        entity.setTitle(song.title());
        entity.setArtistId(song.artistId());
        entity.setLanguageCode(song.languageCode());
        entity.setCefrLevel(song.cefrLevel());
        entity.setDurationMs(song.durationMs());
        entity.setStatus(song.status());
        entity.setFailureReason(song.failureReason());
        if (song.run() != null) {
            entity.setAnalysisRunId(song.run().id());
            entity.setAnalysisStartedAt(song.run().startedAt());
        }
        entity.setVersion(song.version()); // null = new row, otherwise checked against the database
        entity.setLicenseType(song.licenseType());
        entity.setLicenseNote(song.licenseNote());
        entity.setAudioKey(song.audioKey().value());
        if (song.cover() != null) {
            entity.setCoverKey(song.cover().key().value());
            entity.setCoverNote(song.cover().note());
        }
        entity.setSyncGranularity(song.syncGranularity());
        entity.setPublishedAt(song.publishedAt());

        List<SongLineEntity> lineEntities = song.lines().stream()
                .map(line -> toLineEntity(line, entity))
                .toList();

        // Fill the entity's own list: with orphanRemoval, Hibernate must keep the list it knows.
        entity.getLines().clear();
        entity.getLines().addAll(lineEntities);

        return entity;
    }

    private SongLineEntity toLineEntity(SongLine line, SongEntity parent) {
        SongLineEntity entity = new SongLineEntity();
        entity.setId(line.id());
        entity.setSong(parent); // the line owns the foreign key; without it song_id would be null
        entity.setLineIndex(line.lineIndex());
        entity.setRawText(line.rawText());
        entity.setStartMs(line.startMs());
        entity.setEndMs(line.endMs());
        entity.setInstrumental(line.instrumental());
        entity.setContextualTranslation(line.contextualTranslation());
        entity.setCulturalNote(line.culturalNote());
        return entity;
    }

    public Song toDomain(SongEntity entity) {
        List<SongLine> lines = entity.getLines().stream()
                .map(this::toDomainLine)
                .toList();

        return new Song(
                entity.getId(), new Slug(entity.getSlug()), entity.getTitle(), entity.getArtistId(),
                entity.getLanguageCode(), entity.getCefrLevel(), entity.getDurationMs(),
                entity.getStatus(), entity.getFailureReason(),
                entity.getAnalysisRunId() == null ? null
                        : new AnalysisRun(entity.getAnalysisRunId(), entity.getAnalysisStartedAt()),
                entity.getLicenseType(), entity.getLicenseNote(),
                new AudioKey(entity.getAudioKey()), coverOf(entity), entity.getSyncGranularity(),
                lines, entity.getVersion(), entity.getCreatedAt(), entity.getPublishedAt()
        );
    }

    private static Cover coverOf(SongEntity entity) {
        return entity.getCoverKey() == null ? null : new Cover(new CoverKey(entity.getCoverKey()), entity.getCoverNote());
    }

    private SongLine toDomainLine(SongLineEntity entity) {
        return new SongLine(
                entity.getId(), entity.getLineIndex(), entity.getRawText(),
                entity.getStartMs(), entity.getEndMs(), entity.isInstrumental(),
                entity.getContextualTranslation(), entity.getCulturalNote()
        );
    }
}