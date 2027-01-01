package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.catalog.PublishedSongs;
import de.anashabib.lyricsync.catalog.SongLibrary;
import de.anashabib.lyricsync.learning.application.port.in.ProgressUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Progress;
import de.anashabib.lyricsync.learning.application.port.in.dto.Progress.Level;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ProgressService implements ProgressUseCase {

    private final LearnerStore learners;
    private final PublishedSongs songs;
    private final SongLibrary library;

    @Override
    public Progress get(UUID accountId) {
        Map<UUID, String> completed = songs.levelsOf(learners.completedSongs(accountId));
        Map<String, Integer> published = songs.countPerLevel();
        return new Progress(
                Stream.of(CefrLevel.values()).map(Enum::name)
                        .map(level -> new Level(level, Collections.frequency(completed.values(), level), published.getOrDefault(level, 0)))
                        .toList(),
                completed.keySet());
    }

    @Override
    public SongLibrary.Page notCompleted(UUID accountId, String level, String category, String order, int page) {
        return library.without(learners.completedSongs(accountId), level, category, order, page);
    }
}
