package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.ArithmeticPuzzleProvider;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The provider's contract, checked by substitution: put the expected answer
 * back where the {@code ?} is and evaluate the displayed equation — the two
 * sides must agree, with no other value making them agree.
 */
class ArithmeticPuzzleProviderTest {

    private final ArithmeticPuzzleProvider provider = new ArithmeticPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 777L))
                    .isEqualTo(provider.create(difficulty, 777L));
        }
    }

    @Test
    @DisplayName("substituting the answer back satisfies the displayed equation, uniquely")
    void answersSatisfyEquations() {
        for (long seed = 1; seed <= 80; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                List<String> tokens = challenge.sequence();
                assertThat(tokens.stream().filter("?"::equals)).as("seed %d %s", seed, difficulty).hasSize(1);
                assertThat(new HashSet<>(challenge.options())).hasSize(4);
                assertThat(challenge.options()).contains(challenge.expectedAnswer());

                List<String> solved = tokens.stream()
                        .map(token -> token.equals("?") ? challenge.expectedAnswer() : token)
                        .toList();
                int equalsAt = solved.indexOf("=");
                long lhs = evaluate(solved.subList(0, equalsAt));
                long rhs = evaluate(solved.subList(equalsAt + 1, solved.size()));
                assertThat(lhs).as("seed %d %s tokens %s", seed, difficulty, tokens).isEqualTo(rhs);
                assertThat(Long.parseLong(challenge.expectedAnswer())).isPositive();
            }
        }
    }

    /** Integer evaluator for + - × ÷ with parentheses and usual precedence. */
    private static long evaluate(List<String> tokens) {
        Deque<String> work = new ArrayDeque<>(tokens);
        long value = parseExpression(work);
        assertThat(work).as("evaluator consumed all tokens").isEmpty();
        return value;
    }

    private static long parseExpression(Deque<String> tokens) {
        long value = parseTerm(tokens);
        while (!tokens.isEmpty() && (tokens.peek().equals("+") || tokens.peek().equals("-"))) {
            String operator = tokens.poll();
            long rhs = parseTerm(tokens);
            value = "+".equals(operator) ? value + rhs : value - rhs;
        }
        return value;
    }

    private static long parseTerm(Deque<String> tokens) {
        long value = parseFactor(tokens);
        while (!tokens.isEmpty() && (tokens.peek().equals("×") || tokens.peek().equals("÷"))) {
            String operator = tokens.poll();
            long rhs = parseFactor(tokens);
            value = "×".equals(operator) ? value * rhs : value / rhs;
        }
        return value;
    }

    private static long parseFactor(Deque<String> tokens) {
        String token = tokens.poll();
        if ("(".equals(token)) {
            long value = parseExpression(tokens);
            assertThat(tokens.poll()).isEqualTo(")");
            return value;
        }
        return Long.parseLong(token);
    }
}
