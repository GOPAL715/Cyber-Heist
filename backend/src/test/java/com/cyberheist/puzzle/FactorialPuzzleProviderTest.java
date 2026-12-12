package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.FactorialPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FactorialPuzzleProviderTest {

    private final FactorialPuzzleProvider provider = new FactorialPuzzleProvider();

    private static long factorial(int n) {
        long result = 1;
        for (int i = 2; i <= n; i++) {
            result *= i;
        }
        return result;
    }

    /** The test's own evaluation of the shown token, per mode. */
    private static long expectedOf(MissionDifficulty difficulty, String token) {
        if (difficulty == MissionDifficulty.ELITE) {
            long value = Long.parseLong(token);
            for (int n = 1; ; n++) {
                if (factorial(n) == value) {
                    return n;
                }
            }
        }
        String[] parts = token.split(" ");
        // "6! + 5" / "7! - 12" / "4! × 3"
        int n = Integer.parseInt(parts[0].replace("!", ""));
        long tail = Long.parseLong(parts[2]);
        return switch (parts[1]) {
            case "+" -> factorial(n) + tail;
            case "-" -> factorial(n) - tail;
            default -> factorial(n) * tail;
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 131313L))
                    .isEqualTo(provider.create(difficulty, 131313L));
        }
    }

    @Test
    @DisplayName("answers match the shown factorial arithmetic (inverted at ELITE)")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                assertThat(Long.parseLong(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedOf(difficulty, challenge.sequence().get(0)));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
