package de.anashabib.lyricsync.learning.adapter.in.web.dto;

import de.anashabib.lyricsync.learning.domain.model.Learner;

import java.util.List;

/** @param level null until the learner chose one, like the name */
public record LearnerResponse(String displayName, String level, List<String> learningReasons, int dailyGoal, String timezone,
                              Settings settings, List<String> hintsSeen) {

    public record Settings(double playbackSpeed, boolean genderColours) {
    }

    public static LearnerResponse from(Learner learner) {
        return new LearnerResponse(learner.displayName(), learner.level() == null ? null : learner.level().name(),
                learner.learningReasons().stream().sorted().map(Enum::name).toList(), learner.dailyGoal(), learner.timezone(),
                new Settings(learner.playbackSpeed(), learner.genderColours()), learner.hintsSeen().stream().sorted().toList());
    }
}
