package de.anashabib.lyricsync.identity.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Tries to log in with one email address. After three, each one has to wait longer, up to a minute. The
 * account is never locked: a stranger could use that to keep its owner out.
 */
public record LoginAttempts(int tries, Instant nextTryAt) {

    private static final int FREE_TRIES = 3;
    private static final Duration FIRST_WAIT = Duration.ofSeconds(5);
    private static final Duration LONGEST_WAIT = Duration.ofMinutes(1);
    /** After a day without a try, counting starts again. */
    public static final Duration FORGOTTEN_AFTER = Duration.ofDays(1);

    public static LoginAttempts none(Instant now) {
        return new LoginAttempts(0, now);
    }

    /** How long the next try has to wait; zero if it may happen now. */
    public Duration waitingTime(Instant now) {
        return tries >= FREE_TRIES && now.isBefore(nextTryAt) ? Duration.between(now, nextTryAt) : Duration.ZERO;
    }

    /** Counted before the password is checked, so many tries at the same moment can't slip through. */
    public LoginAttempts another(Instant now) {
        int count = now.isAfter(nextTryAt.plus(FORGOTTEN_AFTER)) ? 1 : tries + 1;
        return new LoginAttempts(count, now.plus(waitAfter(count)));
    }

    private static Duration waitAfter(int count) {
        if (count < FREE_TRIES) {
            return Duration.ZERO;
        }
        Duration wait = FIRST_WAIT.multipliedBy(1L << Math.min(count - FREE_TRIES, 10));
        return wait.compareTo(LONGEST_WAIT) > 0 ? LONGEST_WAIT : wait;
    }
}
