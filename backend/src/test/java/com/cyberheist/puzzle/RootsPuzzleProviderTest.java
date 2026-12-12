package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.RootsPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RootsPuzzleProviderTest {

    private final RootsPuzzleProvider provider = new RootsPuzzleProvider();

    /** The test's own root search: the integer whose power is the shown value. */
    private static int expectedRoot(String token) {
        int degree = token.startsWith("√") ? 2 : 3;
        long value = Long.parseLong(token.substring(1));
        for (int candidate = 1; ; candidate++) {
            long power = 1;
            for (int i = 0; i < degree; i++) {
                power *= candidate;
            }
            if (power == value) {
                return candidate;
            }
            if (power > value) {
                throw new AssertionError("no exact root for " + token);
            }
        }
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 808080L))
                    .isEqualTo(provider.create(difficulty, 808080L));
        }
    }

    @Test
    @DisplayName("square modes are square roots, cube modes cube roots, answers exact")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String token = challenge.sequence().get(0);

                boolean square = difficulty == MissionDifficulty.EASY || difficulty == MissionDifficulty.MEDIUM;
                assertThat(token.startsWith(square ? "√" : "∛"))
                        .as(where)
                        .isTrue();
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedRoot(token));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
