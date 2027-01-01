package de.anashabib.lyricsync.identity.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptsTest {

    private Instant now = Instant.parse("2026-12-30T12:00:00Z");

    @Test
    void waitsLongerAfterEveryTryButNeverLongerThanAMinute() {
        LoginAttempts attempts = LoginAttempts.none(now);
        List<Long> waits = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            attempts = attempts.another(now);
            waits.add(attempts.waitingTime(now).toSeconds());
            now = attempts.nextTryAt();
        }
        assertThat(waits).startsWith(0L, 0L, 5L, 10L, 20L, 40L, 60L, 60L).endsWith(60L);
    }

    @Test
    void theFirstTriesNeverWaitEvenWhenTheStoredTimeIsABitLater() {
        // PostgreSQL rounds nanoseconds up to microseconds; and two tries can arrive at the same moment
        assertThat(new LoginAttempts(0, now.plusNanos(300)).waitingTime(now)).isZero();
        assertThat(new LoginAttempts(2, now.plusMillis(20)).waitingTime(now)).isZero();
        assertThat(new LoginAttempts(3, now.plusSeconds(5)).waitingTime(now)).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void startsAgainAfterADay() {
        LoginAttempts attempts = new LoginAttempts(20, now);
        assertThat(attempts.another(now.plus(Duration.ofHours(25))).tries()).isEqualTo(1);
        assertThat(attempts.another(now.plus(Duration.ofHours(23))).tries()).isEqualTo(21);
    }
}
