package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.EquationPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EquationPuzzleProviderTest {

    private final EquationPuzzleProvider provider = new EquationPuzzleProvider();

    /** Parses one side into [x-coefficient, constant]; plain numbers have coefficient 0. */
    private static int[] parseSide(String side) {
        String cleaned = side.replace(" ", "");
        int xIndex = cleaned.indexOf('x');
        if (xIndex < 0) {
            return new int[]{0, Integer.parseInt(cleaned)};
        }
        int coefficient = Integer.parseInt(cleaned.substring(0, xIndex));
        String rest = cleaned.substring(xIndex + 1);
        int constant = rest.isEmpty() ? 0 : Integer.parseInt(rest);
        return new int[]{coefficient, constant};
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 31337L))
                    .isEqualTo(provider.create(difficulty, 31337L));
        }
    }

    @Test
    @DisplayName("the answer is the equation's actual solution, positive and integer")
    void answersSolveTheEquation() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");

                String[] sides = challenge.sequence().get(0).split("=");
                assertThat(sides).as(where).hasSize(2);
                int[] left = parseSide(sides[0]);
                int[] right = parseSide(sides[1]);

                boolean twoSided = difficulty == MissionDifficulty.HARD || difficulty == MissionDifficulty.ELITE;
                if (twoSided) {
                    assertThat(right[0]).as(where + " must put x on both sides").isPositive();
                } else {
                    assertThat(right[0]).as(where + " must be one-sided").isZero();
                }

                int divisor = left[0] - right[0];
                int dividend = right[1] - left[1];
                assertThat(divisor).as(where).isNotZero();
                assertThat(dividend % divisor).as(where + " must solve integrally").isZero();
                int solution = dividend / divisor;
                assertThat(solution).as(where).isPositive();
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where).isEqualTo(solution);

                // The claimed answer must satisfy the equation as written.
                int answer = Integer.parseInt(challenge.expectedAnswer());
                assertThat(left[0] * answer + left[1]).as(where)
                        .isEqualTo(right[0] * answer + right[1]);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
