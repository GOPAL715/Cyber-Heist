package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.MemoryPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MemoryPuzzleProviderTest {

    private final MemoryPuzzleProvider provider = new MemoryPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 777L))
                    .isEqualTo(provider.create(difficulty, 777L));
        }
    }

    @Test
    @DisplayName("lengths follow difficulty and exactly one option is the true sequence")
    void lengthsAndSingleCorrectOption() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                int expectedLength = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 5;
                    case HARD -> 7;
                    case ELITE -> 9;
                };
                assertThat(challenge.sequence()).as("seed %d %s", seed, difficulty)
                        .hasSize(expectedLength);
                assertThat(challenge.expectedAnswer())
                        .isEqualTo(String.join(" ", challenge.sequence()));
                assertThat(new HashSet<>(challenge.options())).as("seed %d %s", seed, difficulty)
                        .hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as("seed %d %s must offer the answer exactly once", seed, difficulty)
                        .containsExactly(challenge.expectedAnswer());
                // Every distractor differs from the true sequence somewhere.
                for (String option : challenge.options()) {
                    if (!option.equals(challenge.expectedAnswer())) {
                        assertThat(List.of(option.split(" ")))
                                .as("seed %d %s distractor %s", seed, difficulty, option)
                                .isNotEqualTo(challenge.sequence());
                    }
                }
            }
        }
    }
}
