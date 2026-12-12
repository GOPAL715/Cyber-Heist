package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.TemperaturePuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TemperaturePuzzleProviderTest {

    private final TemperaturePuzzleProvider provider = new TemperaturePuzzleProvider();

    private static double parseValue(String token) {
        return Double.parseDouble(token.replaceAll("[^0-9.\\-]", ""));
    }

    private static char unitOf(String token) {
        return token.charAt(token.length() - 1);
    }

    /** The test's own conversion table, keyed by the shown and asked scales. */
    private static String expectedOf(String shownToken, String expectedAnswer) {
        double value = parseValue(shownToken);
        char from = unitOf(shownToken);
        char to = unitOf(expectedAnswer);
        double celsius;
        if (from == 'C') {
            celsius = value;
        } else if (from == 'F') {
            celsius = (value - 32) * 5 / 9;
        } else {
            celsius = value - 273.15;
        }
        return switch (to) {
            case 'C' -> Math.round(celsius) + "°C";
            case 'F' -> Math.round(celsius * 9 / 5 + 32) + "°F";
            default -> String.format("%.2fK", celsius + 273.15);
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 212121L))
                    .isEqualTo(provider.create(difficulty, 212121L));
        }
    }

    @Test
    @DisplayName("answers are the exact conversions, in the asked scale, offered exactly once")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");

                char expectedUnit = switch (difficulty) {
                    case EASY -> 'F';
                    case MEDIUM, HARD -> 'C';
                    case ELITE -> 'K';
                };
                assertThat(unitOf(challenge.expectedAnswer()))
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
                    assertThat(unitOf(option)).as(where).isEqualTo(expectedUnit);
                }
            }
        }
    }
}
