package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.FibonacciPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FibonacciPuzzleProviderTest {

    private final FibonacciPuzzleProvider provider = new FibonacciPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 112358L))
                    .isEqualTo(provider.create(difficulty, 112358L));
        }
    }

    @Test
    @DisplayName("every shown term is the sum of the previous two and the answer continues it")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");

                int expectedShown = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 5;
                    case HARD -> 6;
                    case ELITE -> 7;
                };
                assertThat(tokens).as(where).hasSize(expectedShown + 1);

                List<Long> terms = tokens.subList(0, tokens.size() - 1).stream()
                        .map(Long::parseLong)
                        .toList();
                for (int i = 2; i < terms.size(); i++) {
                    assertThat(terms.get(i))
                            .as(where + " term " + i)
                            .isEqualTo(terms.get(i - 1) + terms.get(i - 2));
                }
                long expected = terms.get(terms.size() - 1) + terms.get(terms.size() - 2);
                assertThat(Long.parseLong(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expected);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
