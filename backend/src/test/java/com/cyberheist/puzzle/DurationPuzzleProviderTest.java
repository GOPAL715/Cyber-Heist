package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.DurationPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DurationPuzzleProviderTest {

    private final DurationPuzzleProvider provider = new DurationPuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("min")) {
            return "min";
        }
        if (token.endsWith("s")) {
            return "s";
        }
        return "h";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "h"
                : (tenths / 10) + "." + (tenths % 10) + "h";
    }

    /** The test's own conversion, through minutes as the common yardstick. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = valueOf(shownToken);
        double minutes = switch (suffixOf(shownToken)) {
            case "s" -> value / 60;
            case "h" -> value * 60;
            default -> value;
        };
        return switch (suffixOf(expectedAnswer)) {
            case "s" -> Math.round(minutes * 60) + "s";
            case "h" -> formatTenths((int) Math.round(minutes * 10 / 60));
            default -> Math.round(minutes) + "min";
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 606060L))
                    .isEqualTo(provider.create(difficulty, 606060L));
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

                String expectedUnit = switch (difficulty) {
                    case EASY, ELITE -> "min";
                    case MEDIUM -> "s";
                    case HARD -> "h";
                };
                assertThat(suffixOf(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedUnit);
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(expectedOf(challenge.sequence().get(0), challenge.expectedAnswer()));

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
