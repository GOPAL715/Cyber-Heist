package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.VietaPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VietaPuzzleProviderTest {

    private final VietaPuzzleProvider provider = new VietaPuzzleProvider();

    /** Parses "x² - 5x + 6 = 0" into [a, b, c] by scanning signed terms. */
    private static int[] coefficients(String equation) {
        String body = equation.replace(" = 0", "");
        int a = 0;
        int b = 0;
        int c = 0;
        int sign = 1;
        int index = 0;
        if (body.startsWith("-")) {
            sign = -1;
            index = 1;
        }
        StringBuilder term = new StringBuilder();
        for (int i = index; i <= body.length(); i++) {
            char ch = i < body.length() ? body.charAt(i) : '+';
            if (ch == '+' || ch == '-') {
                String t = term.toString();
                if (t.endsWith("x²")) {
                    String coeff = t.substring(0, t.length() - 2);
                    a += sign * (coeff.isEmpty() ? 1 : Integer.parseInt(coeff));
                } else if (t.endsWith("x")) {
                    String coeff = t.substring(0, t.length() - 1);
                    b += sign * (coeff.isEmpty() ? 1 : Integer.parseInt(coeff));
                } else if (!t.isEmpty()) {
                    c += sign * Integer.parseInt(t);
                }
                term.setLength(0);
                sign = ch == '-' ? -1 : 1;
            } else {
                term.append(ch);
            }
        }
        return new int[]{a, b, c};
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 121212L))
                    .isEqualTo(provider.create(difficulty, 121212L));
        }
    }

    @Test
    @DisplayName("answers match Vieta: sum is -b, product is c, other root completes the sum")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");
                int[] coeff = coefficients(tokens.get(0));
                assertThat(coeff[0]).as(where + " must be monic").isEqualTo(1);

                switch (difficulty) {
                    case EASY, HARD -> assertThat(Integer.parseInt(challenge.expectedAnswer()))
                            .as(where)
                            .isEqualTo(-coeff[1]);
                    case MEDIUM -> assertThat(Integer.parseInt(challenge.expectedAnswer()))
                            .as(where)
                            .isEqualTo(coeff[2]);
                    case ELITE -> {
                        int given = Integer.parseInt(tokens.get(1).substring(2));
                        assertThat(given * given + coeff[1] * given + coeff[2])
                                .as(where + " given root must satisfy the equation")
                                .isZero();
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where)
                                .isEqualTo(-coeff[1] - given);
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
