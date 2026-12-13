package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PuzzleAttemptWindowTest {

    @Test
    @DisplayName("window instants are truncated to milliseconds, duration untouched (Phase 90)")
    void windowInstantsAlignToWirePrecision() {
        Instant started = Instant.parse("2026-12-13T10:15:30.123456789Z");
        Instant expires = started.plusSeconds(114);

        PuzzleAttempt attempt = new PuzzleAttempt(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                PuzzleType.SEQUENCE, MissionDifficulty.EASY, 42L, started, expires, 1);

        assertThat(attempt.getStartedAt()).isEqualTo(started.truncatedTo(ChronoUnit.MILLIS));
        assertThat(attempt.getExpiresAt()).isEqualTo(expires.truncatedTo(ChronoUnit.MILLIS));
        assertThat(attempt.getStartedAt().getNano() % 1_000_000).isZero();
        assertThat(attempt.getExpiresAt().getNano() % 1_000_000).isZero();
        assertThat(Duration.between(attempt.getStartedAt(), attempt.getExpiresAt()))
                .isEqualTo(Duration.ofSeconds(114));
    }
}
