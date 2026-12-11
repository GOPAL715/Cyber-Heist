package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.RomanPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RomanPuzzleProviderTest {

    private final RomanPuzzleProvider provider = new RomanPuzzleProvider();

    /** The test's own decimal-to-Roman conversion, written independently. */
    private static String expectedRoman(int value) {
        int[] amounts = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        int remaining = value;
        for (int i = 0; i < amounts.length; i++) {
            while (remaining >= amounts[i]) {
                out.append(symbols[i]);
                remaining -= amounts[i];
            }
        }
        return out.toString();
    }

    /** The test's own Roman-to-decimal parser (subtractive reading). */
    private static int expectedDecimal(String roman) {
        int total = 0;
        for (int i = 0; i < roman.length(); i++) {
            int current = symbolValue(roman.charAt(i));
            int next = i + 1 < roman.length() ? symbolValue(roman.charAt(i + 1)) : 0;
            total += current < next ? -current : current;
        }
        return total;
    }

    private static int symbolValue(char symbol) {
        return switch (symbol) {
            case 'M' -> 1000;
            case 'D' -> 500;
            case 'C' -> 100;
            case 'L' -> 50;
            case 'X' -> 10;
            case 'V' -> 5;
            default -> 1;
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 777L))
                    .isEqualTo(provider.create(difficulty, 777L));
        }
    }

    @Test
    @DisplayName("answers are the correct conversion in the asked direction, in range")
    void conversionsAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                String shown = challenge.sequence().get(0);
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");

                int min = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 10;
                    case HARD -> 40;
                    case ELITE -> 100;
                };
                int max = switch (difficulty) {
                    case EASY -> 39;
                    case MEDIUM -> 99;
                    case HARD -> 199;
                    case ELITE -> 399;
                };

                if (difficulty == MissionDifficulty.EASY || difficulty == MissionDifficulty.MEDIUM) {
                    int shownValue = Integer.parseInt(shown);
                    assertThat(shownValue).as(where).isBetween(min, max);
                    assertThat(challenge.expectedAnswer())
                            .as(where).isEqualTo(expectedRoman(shownValue));
                } else {
                    assertThat(shown).as(where).matches("[IVXLCDM]+");
                    int expected = expectedDecimal(shown);
                    assertThat(expected).as(where).isBetween(min, max);
                    assertThat(expectedRoman(expected)).as(where).isEqualTo(shown);
                    assertThat(Integer.parseInt(challenge.expectedAnswer()))
                            .as(where).isEqualTo(expected);
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
