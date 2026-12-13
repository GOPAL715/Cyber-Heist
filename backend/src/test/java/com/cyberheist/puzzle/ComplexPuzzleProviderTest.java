package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.ComplexPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComplexPuzzleProviderTest {

    private final ComplexPuzzleProvider provider = new ComplexPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 2718L))
                    .isEqualTo(provider.create(difficulty, 2718L));
        }
    }

    @Test
    @DisplayName("the answer re-derives from the shown operands by the named operation")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                int[] left = parse(challenge.sequence().get(0));
                int[] right = parse(challenge.sequence().get(1));
                assertThat(left).as(where + " left operand must not be zero").isNotEqualTo(new int[]{0, 0});
                assertThat(right).as(where + " right operand must not be zero").isNotEqualTo(new int[]{0, 0});

                int[] expected = switch (operationOf(challenge.title())) {
                    case "add" -> new int[]{left[0] + right[0], left[1] + right[1]};
                    case "subtract" -> new int[]{left[0] - right[0], left[1] - right[1]};
                    default -> new int[]{
                            left[0] * right[0] - left[1] * right[1],
                            left[0] * right[1] + left[1] * right[0]};
                };
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(format(expected[0], expected[1]));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    assertThat(parse(option))
                            .as(where + " distractor " + option + " must differ in value")
                            .isNotEqualTo(expected);
                }
            }
        }
    }

    private static String operationOf(String title) {
        if (title.startsWith("Add")) {
            return "add";
        }
        if (title.startsWith("Subtract")) {
            return "subtract";
        }
        return "multiply";
    }

    /** Test-side reimplementation of the canonical dressing. */
    private static String format(int real, int imaginary) {
        if (imaginary == 0) {
            return "(" + real + ")";
        }
        if (real == 0) {
            return "(" + imaginary + "i)";
        }
        return imaginary > 0
                ? "(" + real + " + " + imaginary + "i)"
                : "(" + real + " - " + (-imaginary) + "i)";
    }

    /** Parses every canonical dressing back to [real, imaginary]. */
    private static int[] parse(String token) {
        String inner = token.substring(1, token.length() - 1);
        if (inner.matches("-?\\d+")) {
            return new int[]{Integer.parseInt(inner), 0};
        }
        if (inner.matches("-?\\d+i")) {
            return new int[]{0, Integer.parseInt(inner.substring(0, inner.length() - 1))};
        }
        boolean add = inner.contains(" + ");
        String[] parts = inner.split(add ? " \\+ " : " - ");
        int real = Integer.parseInt(parts[0]);
        int magnitude = Integer.parseInt(parts[1].substring(0, parts[1].length() - 1));
        return new int[]{real, add ? magnitude : -magnitude};
    }
}
