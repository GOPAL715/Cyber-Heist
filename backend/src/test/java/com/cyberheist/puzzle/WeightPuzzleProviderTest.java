package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.WeightPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WeightPuzzleProviderTest {

    /** Kilograms per pound, the exact international definition. */
    private static final double KG_PER_LB = 0.45359237;

    private final WeightPuzzleProvider provider = new WeightPuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("kg")) {
            return "kg";
        }
        if (token.endsWith("lb")) {
            return "lb";
        }
        return "g";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    /** The test's own conversion, through kilograms as the common yardstick. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = valueOf(shownToken);
        double kilograms = switch (suffixOf(shownToken)) {
            case "g" -> value / 1000;
            case "lb" -> value * KG_PER_LB;
            default -> value;
        };
        return switch (suffixOf(expectedAnswer)) {
            case "g" -> Math.round(kilograms * 1000) + "g";
            case "lb" -> String.format("%.2flb", kilograms / KG_PER_LB);
            default -> suffixOf(shownToken).equals("lb")
                    ? String.format("%.2fkg", kilograms)
                    : Math.round(kilograms) + "kg";
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 999888L))
                    .isEqualTo(provider.create(difficulty, 999888L));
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
                    case EASY, HARD -> "kg";
                    case MEDIUM -> "g";
                    case ELITE -> "lb";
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
