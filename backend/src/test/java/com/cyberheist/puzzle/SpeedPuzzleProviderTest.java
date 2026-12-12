package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.SpeedPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SpeedPuzzleProviderTest {

    /** Kilometers per hour per mile per hour, the exact international definition. */
    private static final double KMH_PER_MPH = 1.609344;

    private final SpeedPuzzleProvider provider = new SpeedPuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("km/h")) {
            return "km/h";
        }
        if (token.endsWith("mph")) {
            return "mph";
        }
        return "m/s";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "km/h"
                : (tenths / 10) + "." + (tenths % 10) + "km/h";
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 363636L))
                    .isEqualTo(provider.create(difficulty, 363636L));
        }
    }

    @Test
    @DisplayName("answers are the exact conversions, in the asked unit, offered exactly once")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String shown = challenge.sequence().get(0);
                String expectedUnit = switch (difficulty) {
                    case EASY -> "m/s";
                    case MEDIUM, HARD -> "km/h";
                    case ELITE -> "mph";
                };
                assertThat(suffixOf(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedUnit);

                switch (difficulty) {
                    case EASY -> {
                        double kmh = valueOf(shown);
                        assertThat(Math.round(kmh / 3.6)).as(where)
                                .isEqualTo((int) valueOf(challenge.expectedAnswer()));
                    }
                    case MEDIUM -> {
                        int ms = (int) valueOf(shown);
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(formatTenths(ms * 36));
                    }
                    case HARD -> {
                        int mph = (int) valueOf(shown);
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(String.format("%.2fkm/h", mph * KMH_PER_MPH));
                    }
                    case ELITE -> {
                        int kmh = (int) valueOf(shown);
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(String.format("%.2fmph", kmh / KMH_PER_MPH));
                    }
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    assertThat(suffixOf(option)).as(where).isEqualTo(expectedUnit);
                }
            }
        }
    }
}
