package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.BinaryPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BinaryPuzzleProviderTest {

    private final BinaryPuzzleProvider provider = new BinaryPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 99L))
                    .isEqualTo(provider.create(difficulty, 99L));
        }
    }

    @Test
    @DisplayName("answers convert correctly at every difficulty with exactly one valid option")
    void conversionsAreCorrectAndUnambiguous() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String shown = challenge.sequence().get(0);
                String answer = challenge.expectedAnswer();

                int expectedLength = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 6;
                    case HARD -> 0;
                    case ELITE -> 8;
                };
                if (difficulty == MissionDifficulty.HARD) {
                    assertThat(Integer.parseInt(shown, 2))
                            .as("seed %d HARD", seed)
                            .isEqualTo(Integer.parseInt(answer));
                } else {
                    assertThat(answer).as("seed %d %s width", seed, difficulty)
                            .hasSize(expectedLength);
                    assertThat(Integer.parseInt(answer, 2))
                            .as("seed %d %s", seed, difficulty)
                            .isEqualTo(Integer.parseInt(shown));
                }

                assertThat(new HashSet<>(challenge.options())).as("seed %d %s", seed, difficulty)
                        .hasSize(4);
                assertThat(challenge.options().stream().filter(option -> option.equals(answer)))
                        .as("seed %d %s must offer the answer exactly once", seed, difficulty)
                        .containsExactly(answer);
            }
        }
    }
}
