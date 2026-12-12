package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.FractionPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FractionPuzzleProviderTest {

    private final FractionPuzzleProvider provider = new FractionPuzzleProvider();

    private static int[] parseFraction(String token) {
        String[] parts = token.trim().split("/");
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    private static String reduced(int numerator, int denominator) {
        int divisor = gcd(numerator, denominator);
        return (numerator / divisor) + "/" + (denominator / divisor);
    }

    /** Cross-multiplication equality: the value test a distractor must fail. */
    private static boolean sameValue(String optionFraction, String answerFraction) {
        int[] option = parseFraction(optionFraction);
        int[] answer = parseFraction(answerFraction);
        return option[0] * answer[1] == answer[0] * option[1];
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 2024L))
                    .isEqualTo(provider.create(difficulty, 2024L));
        }
    }

    @Test
    @DisplayName("answers are correct, reduced, and no distractor shares their value")
    void answersAreCorrectAndUnambiguous() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");

                switch (difficulty) {
                    case EASY, MEDIUM -> {
                        int[] shown = parseFraction(tokens.get(0));
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(reduced(shown[0], shown[1]));
                    }
                    case HARD -> {
                        int[] left = parseFraction(tokens.get(0));
                        int[] right = parseFraction(tokens.get(1));
                        int cross = left[0] * right[1] - right[0] * left[1];
                        String expected = cross == 0 ? "=" : (cross > 0 ? ">" : "<");
                        assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);
                        assertThat(challenge.options())
                                .as(where)
                                .containsExactlyInAnyOrder(">", "<", "=");
                    }
                    case ELITE -> {
                        String[] terms = tokens.get(0).split("\\+");
                        int[] first = parseFraction(terms[0]);
                        int[] second = parseFraction(terms[1]);
                        int numerator = first[0] * second[1] + second[0] * first[1];
                        int denominator = first[1] * second[1];
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(reduced(numerator, denominator));
                    }
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(challenge.options().size());
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());

                if (difficulty != MissionDifficulty.HARD) {
                    for (String option : challenge.options()) {
                        if (!option.equals(challenge.expectedAnswer())) {
                            assertThat(sameValue(option, challenge.expectedAnswer()))
                                    .as(where + " distractor " + option + " must differ in value")
                                    .isFalse();
                        }
                    }
                }
            }
        }
    }
}
