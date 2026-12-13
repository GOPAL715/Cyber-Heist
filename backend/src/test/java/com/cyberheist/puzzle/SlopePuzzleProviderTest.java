package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.SlopePuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SlopePuzzleProviderTest {

    private final SlopePuzzleProvider provider = new SlopePuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 3407L))
                    .isEqualTo(provider.create(difficulty, 3407L));
        }
    }

    @Test
    @DisplayName("the answer is the reduced rise over run between the shown points")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                int[] first = point(challenge.sequence().get(0));
                int[] second = point(challenge.sequence().get(1));
                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");

                int dx = second[0] - first[0];
                int dy = second[1] - first[1];
                assertThat(dx).as(where + " run must be non-zero").isNotZero();

                int divisor = gcd(Math.abs(dy), Math.abs(dx));
                int numerator = dy / divisor;
                int denominator = dx / divisor;
                if (denominator < 0) {
                    numerator = -numerator;
                    denominator = -denominator;
                }
                String expected = numerator == 0 ? "0"
                        : denominator == 1 ? Integer.toString(numerator)
                        : numerator + "/" + denominator;
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);

                // The answer itself must be in lowest terms.
                int[] answerParts = fraction(challenge.expectedAnswer());
                assertThat(gcd(Math.abs(answerParts[0]), answerParts[1]))
                        .as(where + " answer must be reduced")
                        .isEqualTo(1);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    int[] optionParts = fraction(option);
                    assertThat(optionParts[0] * answerParts[1])
                            .as(where + " distractor " + option + " must differ in value")
                            .isNotEqualTo(answerParts[0] * optionParts[1]);
                }
            }
        }
    }

    private static int[] point(String token) {
        String inner = token.substring(1, token.length() - 1);
        String[] parts = inner.split(",");
        return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
    }

    private static int[] fraction(String value) {
        int slash = value.indexOf('/');
        if (slash < 0) {
            return new int[]{Integer.parseInt(value), 1};
        }
        return new int[]{
                Integer.parseInt(value.substring(0, slash)),
                Integer.parseInt(value.substring(slash + 1))};
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }
}
