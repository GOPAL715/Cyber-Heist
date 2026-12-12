package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.LengthPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LengthPuzzleProviderTest {

    private final LengthPuzzleProvider provider = new LengthPuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("km")) {
            return "km";
        }
        if (token.endsWith("cm")) {
            return "cm";
        }
        if (token.endsWith("in")) {
            return "in";
        }
        return "m";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    /** The test's own conversion, through meters as the common yardstick. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = valueOf(shownToken);
        double meters = switch (suffixOf(shownToken)) {
            case "km" -> value * 1000;
            case "cm" -> value / 100;
            case "in" -> value * 2.54 / 100;
            default -> value;
        };
        return switch (suffixOf(expectedAnswer)) {
            case "cm" -> suffixOf(shownToken).equals("in")
                    ? String.format("%.2fcm", meters * 100)
                    : Math.round(meters * 100) + "cm";
            case "km" -> String.format("%.1fkm", meters / 1000);
            case "in" -> Math.round(meters * 100 / 2.54) + "in";
            default -> Math.round(meters) + "m";
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 747474L))
                    .isEqualTo(provider.create(difficulty, 747474L));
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
                    case EASY, ELITE -> "cm";
                    case MEDIUM, HARD -> "m";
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
