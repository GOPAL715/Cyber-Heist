package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.AreaPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AreaPuzzleProviderTest {

    private final AreaPuzzleProvider provider = new AreaPuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("km²")) {
            return "km²";
        }
        if (token.endsWith("cm²")) {
            return "cm²";
        }
        if (token.endsWith("ha")) {
            return "ha";
        }
        return "m²";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    /** The test's own conversion, through square meters as the common yardstick. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = valueOf(shownToken);
        double squareMeters = switch (suffixOf(shownToken)) {
            case "km²" -> value * 1_000_000;
            case "cm²" -> value / 10000;
            case "ha" -> value * 10000;
            default -> value;
        };
        return switch (suffixOf(expectedAnswer)) {
            case "cm²" -> Math.round(squareMeters * 10000) + "cm²";
            case "km²" -> squareMeters / 1_000_000 + "km²";
            case "ha" -> squareMeters / 10000 + "ha";
            default -> Math.round(squareMeters) + "m²";
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 707070L))
                    .isEqualTo(provider.create(difficulty, 707070L));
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
                    case EASY -> "cm²";
                    case MEDIUM, HARD, ELITE -> "m²";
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
