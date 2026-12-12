package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.FunctionsPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FunctionsPuzzleProviderTest {

    private final FunctionsPuzzleProvider provider = new FunctionsPuzzleProvider();

    /** The test's own expression evaluator over the shown tokens. */
    private static long evaluate(String expression, long x) {
        long total = 0;
        int index = 0;
        int sign = 1;
        if (expression.startsWith("-")) {
            sign = -1;
            index = 1;
        }
        StringBuilder term = new StringBuilder();
        for (int i = index; i <= expression.length(); i++) {
            char ch = i < expression.length() ? expression.charAt(i) : '+';
            if (ch == '+' || ch == '-') {
                total += sign * termValue(term.toString(), x);
                term.setLength(0);
                sign = ch == '-' ? -1 : 1;
            } else {
                term.append(ch);
            }
        }
        return total;
    }

    private static long termValue(String term, long x) {
        if (term.endsWith("x²")) {
            String coeff = term.substring(0, term.length() - 2);
            long a = coeff.isEmpty() ? 1 : Long.parseLong(coeff);
            return a * x * x;
        }
        if (term.endsWith("x")) {
            String coeff = term.substring(0, term.length() - 1);
            long a = coeff.isEmpty() ? 1 : Long.parseLong(coeff);
            return a * x;
        }
        return Long.parseLong(term);
    }

    private static String expressionOf(String definitionToken) {
        return definitionToken.substring(definitionToken.indexOf('=') + 1);
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 464646L))
                    .isEqualTo(provider.create(difficulty, 464646L));
        }
    }

    @Test
    @DisplayName("answers match the shown function arithmetic in every mode")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");

                switch (difficulty) {
                    case EASY, MEDIUM -> {
                        long x = Long.parseLong(tokens.get(1).substring(2));
                        assertThat(Long.parseLong(challenge.expectedAnswer()))
                                .as(where)
                                .isEqualTo(evaluate(expressionOf(tokens.get(0)), x));
                    }
                    case HARD -> {
                        long x = Long.parseLong(tokens.get(2).substring(2));
                        long inner = evaluate(expressionOf(tokens.get(1)), x);
                        assertThat(Long.parseLong(challenge.expectedAnswer()))
                                .as(where)
                                .isEqualTo(evaluate(expressionOf(tokens.get(0)), inner));
                    }
                    case ELITE -> {
                        long y = Long.parseLong(tokens.get(1).substring(tokens.get(1).indexOf('=') + 1));
                        long expected = -1;
                        for (long candidate = 0; candidate < 10000; candidate++) {
                            if (evaluate(expressionOf(tokens.get(0)), candidate) == y) {
                                expected = candidate;
                                break;
                            }
                        }
                        assertThat(expected).as(where + " must be solvable").isGreaterThanOrEqualTo(0);
                        assertThat(Long.parseLong(challenge.expectedAnswer()))
                                .as(where)
                                .isEqualTo(expected);
                    }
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
