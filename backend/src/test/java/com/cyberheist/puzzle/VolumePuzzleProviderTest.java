package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.VolumePuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VolumePuzzleProviderTest {

    /** Liters per gallon, the exact US liquid definition. */
    private static final double LITERS_PER_GALLON = 3.785411784;

    private final VolumePuzzleProvider provider = new VolumePuzzleProvider();

    private static String suffixOf(String token) {
        if (token.endsWith("m³")) {
            return "m³";
        }
        if (token.endsWith("gal")) {
            return "gal";
        }
        if (token.endsWith("ml")) {
            return "ml";
        }
        return "l";
    }

    private static double valueOf(String token) {
        return Double.parseDouble(token.substring(0, token.length() - suffixOf(token).length()));
    }

    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "m³"
                : (tenths / 10) + "." + (tenths % 10) + "m³";
    }

    /** The test's own conversion, through liters as the common yardstick. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = valueOf(shownToken);
        double liters = switch (suffixOf(shownToken)) {
            case "ml" -> value / 1000;
            case "m³" -> value * 1000;
            case "gal" -> value * LITERS_PER_GALLON;
            default -> value;
        };
        return switch (suffixOf(expectedAnswer)) {
            case "ml" -> Math.round(liters * 1000) + "ml";
            case "m³" -> formatTenths((int) Math.round(liters * 10 / 1000));
            case "gal" -> String.format("%.2fgal", liters / LITERS_PER_GALLON);
            default -> suffixOf(shownToken).equals("gal")
                    ? String.format("%.2fl", liters)
                    : Math.round(liters) + "l";
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 171717L))
                    .isEqualTo(provider.create(difficulty, 171717L));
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
                    case EASY, ELITE -> "l";
                    case MEDIUM -> "ml";
                    case HARD -> "m³";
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
