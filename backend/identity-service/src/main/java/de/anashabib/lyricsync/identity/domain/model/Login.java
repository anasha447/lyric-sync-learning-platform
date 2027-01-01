package de.anashabib.lyricsync.identity.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** One sign-in in one browser. It lasts as long as the learner keeps coming back. */
public record Login(UUID id, UUID accountId, boolean keepSignedIn, Instant startedAt, Instant expiresAt) {

    private static final Duration WITHOUT_A_VISIT = Duration.ofDays(25);
    // the browser forgets this login when it closes; the server can't see that, so it forgets a day later
    private static final Duration UNTIL_THE_BROWSER_CLOSES = Duration.ofDays(1);
    /** Two open tabs may renew at the same moment; the slower one still has the token the faster one has used. */
    private static final Duration SECOND_TAB = Duration.ofSeconds(30);
    private static final Duration FRESH = Duration.ofMinutes(10);

    public static Login start(UUID accountId, boolean keepSignedIn, Instant now) {
        return new Login(UUID.randomUUID(), accountId, keepSignedIn, now, now.plus(lifetime(keepSignedIn)));
    }

    public Login visited(Instant now) {
        return new Login(id, accountId, keepSignedIn, startedAt, now.plus(lifetime(keepSignedIn)));
    }

    /** The person has just shown who they are. */
    public boolean isFresh(Instant now) {
        return now.isBefore(startedAt.plus(FRESH));
    }

    public boolean isOver(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public Duration lifetime() {
        return lifetime(keepSignedIn);
    }

    /** A token that was used long ago and comes again: a copy exists, so somebody else may have it. */
    public static boolean isStolen(Instant replacedAt, Instant now) {
        return replacedAt != null && now.isAfter(replacedAt.plus(SECOND_TAB));
    }

    private static Duration lifetime(boolean keepSignedIn) {
        return keepSignedIn ? WITHOUT_A_VISIT : UNTIL_THE_BROWSER_CLOSES;
    }
}
