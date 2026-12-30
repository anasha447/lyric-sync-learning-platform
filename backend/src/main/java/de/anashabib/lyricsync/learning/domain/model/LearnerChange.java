package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;

import java.util.Set;

/**
 * What should be different. Null means: leave it as it is.
 *
 * @param displayName an empty one removes the name
 * @param dailyGoal   reviews a day
 * @param timezone    like "Europe/Berlin"
 * @param hintsSeen   added to the ones already seen; a hint can't be unseen
 */
public record LearnerChange(String displayName, CefrLevel level, Set<LearningReason> learningReasons, Integer dailyGoal,
                            String timezone, Double playbackSpeed, Boolean genderColours, Set<String> hintsSeen) {
}
