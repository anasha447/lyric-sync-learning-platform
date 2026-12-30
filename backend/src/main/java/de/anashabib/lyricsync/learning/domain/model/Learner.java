package de.anashabib.lyricsync.learning.domain.model;

import de.anashabib.lyricsync.learning.domain.model.enums.CefrLevel;
import de.anashabib.lyricsync.learning.domain.model.enums.LearningReason;

import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The learning side of an account.
 *
 * @param displayName     null until the learner gives one
 * @param level           null until the learner chooses one
 * @param guestImportedAt when the answers from the time as a guest were taken over; null if they weren't yet
 */
public record Learner(UUID accountId, String displayName, CefrLevel level, Set<LearningReason> learningReasons, int dailyGoal,
                      String timezone, double playbackSpeed, boolean genderColours, Set<String> hintsSeen,
                      Instant createdAt, Instant guestImportedAt) {

    private static final int MAX_NAME_LENGTH = 30;
    /** 5, 10, 15 or 20 minutes a day. */
    private static final Set<Integer> DAILY_GOALS = Set.of(10, 20, 30, 40);
    private static final double SLOWEST = 0.5;
    private static final int MAX_HINTS = 50;
    private static final Pattern HINT = Pattern.compile("[a-z][a-z-]{0,39}"); // the web app's names, like "press-and-hold"

    public Learner {
        learningReasons = Set.copyOf(learningReasons);
        hintsSeen = Set.copyOf(hintsSeen);
    }

    public static Learner create(UUID accountId, Instant now) {
        return new Learner(accountId, null, null, Set.of(), 10, "UTC", 1, true, Set.of(), now, null);
    }

    public Learner with(LearnerChange change) {
        return new Learner(accountId,
                change.displayName() == null ? displayName : checkedName(change.displayName()),
                change.level() == null ? level : change.level(),
                change.learningReasons() == null ? learningReasons : withoutNulls(change.learningReasons()),
                change.dailyGoal() == null ? dailyGoal : checkedGoal(change.dailyGoal()),
                change.timezone() == null ? timezone : checkedTimezone(change.timezone()),
                change.playbackSpeed() == null ? playbackSpeed : checkedSpeed(change.playbackSpeed()),
                change.genderColours() == null ? genderColours : change.genderColours(),
                change.hintsSeen() == null ? hintsSeen : withHints(change.hintsSeen()),
                createdAt, guestImportedAt);
    }

    /** The answers of the guest fill what is still empty. They never replace what the learner chose with the account. */
    public Learner withGuestAnswers(LearnerChange guest, Instant now) {
        Learner start = create(accountId, createdAt); // still the same as at the start: not chosen yet
        Learner merged = with(new LearnerChange(
                displayName == null ? guest.displayName() : null,
                level == null ? guest.level() : null,
                learningReasons.isEmpty() ? guest.learningReasons() : null,
                dailyGoal == start.dailyGoal ? guest.dailyGoal() : null,
                timezone.equals(start.timezone) ? guest.timezone() : null,
                playbackSpeed == start.playbackSpeed ? guest.playbackSpeed() : null,
                genderColours == start.genderColours ? guest.genderColours() : null,
                guest.hintsSeen()));
        return new Learner(accountId, merged.displayName, merged.level, merged.learningReasons, merged.dailyGoal, merged.timezone,
                merged.playbackSpeed, merged.genderColours, merged.hintsSeen, createdAt, now);
    }

    private static String checkedName(String name) {
        String stripped = name.strip();
        if (stripped.isEmpty()) {
            return null;
        }
        if (stripped.codePointCount(0, stripped.length()) > MAX_NAME_LENGTH) {
            throw new InvalidLearnerException("displayName", "must have " + MAX_NAME_LENGTH + " characters at most");
        }
        if (stripped.chars().anyMatch(Character::isISOControl)) {
            throw new InvalidLearnerException("displayName", "must be one line of text");
        }
        return stripped;
    }

    private static int checkedGoal(int goal) {
        if (!DAILY_GOALS.contains(goal)) {
            throw new InvalidLearnerException("dailyGoal", "must be 10, 20, 30 or 40");
        }
        return goal;
    }

    private static String checkedTimezone(String timezone) {
        if (!ZoneId.getAvailableZoneIds().contains(timezone)) {
            throw new InvalidLearnerException("timezone", "must be a timezone like Europe/Berlin");
        }
        return timezone;
    }

    private static double checkedSpeed(double speed) {
        if (!(speed >= SLOWEST && speed <= 1)) { // written so that NaN fails too
            throw new InvalidLearnerException("playbackSpeed", "must be between " + SLOWEST + " and 1");
        }
        return speed;
    }

    private Set<String> withHints(Set<String> more) {
        Set<String> all = new HashSet<>(hintsSeen);
        for (String hint : withoutNulls(more)) {
            if (!HINT.matcher(hint).matches()) {
                throw new InvalidLearnerException("hintsSeen", "must be names like press-and-hold");
            }
            all.add(hint);
        }
        if (all.size() > MAX_HINTS) {
            throw new InvalidLearnerException("hintsSeen", "must be " + MAX_HINTS + " at most");
        }
        return all;
    }

    // JSON can hold them: ["WORK", null]
    private static <T> Set<T> withoutNulls(Set<T> values) {
        return values.stream().filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
