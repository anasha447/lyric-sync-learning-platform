package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import de.anashabib.lyricsync.learning.application.port.in.dto.StartedSong;
import de.anashabib.lyricsync.learning.domain.model.LearnerChange;
import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * What the browser sends, for a change as well as for a guest who just signed up. Missing fields stay as they are.
 *
 * @param completedSongs only from a guest
 * @param startedSongs   only from a guest: what is under "Continue listening"
 */
public record LearnerRequest(String displayName, CefrLevel level, Set<LearningReason> learningReasons,
                             String timezone, Settings settings, Set<String> hintsSeen, List<UUID> completedSongs,
                             List<StartedSong> startedSongs) {

    public record Settings(Double playbackSpeed, Boolean genderColours) {
    }

    public LearnerChange toChange() {
        return new LearnerChange(displayName, level, learningReasons, timezone,
                settings == null ? null : settings.playbackSpeed(), settings == null ? null : settings.genderColours(), hintsSeen);
    }

    public List<StartedSong> started() {
        return startedSongs == null ? List.of()
                : startedSongs.stream().filter(song -> song != null && song.songId() != null && song.playedAt() != null).toList();
    }

    public List<UUID> songs() {
        return completedSongs == null ? List.of() : completedSongs.stream().filter(Objects::nonNull).toList();
    }
}
