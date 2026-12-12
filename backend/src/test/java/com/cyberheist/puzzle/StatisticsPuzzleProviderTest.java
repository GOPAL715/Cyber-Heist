package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.StatisticsPuzzleProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatisticsPuzzleProviderTest {

    private final StatisticsPuzzleProvider provider = new StatisticsPuzzleProvider();

    /** The test's own statistic for the shown list, per difficulty. */
    private static int expectedOf(MissionDifficulty difficulty, List<Integer> numbers) {
        return switch (difficulty) {
            case EASY -> {
                int sum = numbers.stream().mapToInt(Integer::intValue).sum();
                assertThat(sum % numbers.size()).as("mean lists must divide evenly").isZero();
                yield sum / numbers.size();
            }
            case MEDIUM -> {
                List<Integer> sorted = new ArrayList<>(numbers);
                Collections.sort(sorted);
                assertThat(sorted.size() % 2).as("median lists must be odd").isEqualTo(1);
                yield sorted.get(sorted.size() / 2);
            }
            case HARD -> {
                Map<Integer, Integer> frequencies = new HashMap<>();
                for (int number : numbers) {
                    frequencies.merge(number, 1, Integer::sum);
                }
                int bestValue = -1;
                int bestCount = 0;
                boolean unique = true;
                for (Map.Entry<Integer, Integer> entry : frequencies.entrySet()) {
                    if (entry.getValue() > bestCount) {
                        bestCount = entry.getValue();
                        bestValue = entry.getKey();
                        unique = true;
                    } else if (entry.getValue() == bestCount) {
                        unique = false;
                    }
                }
                assertThat(unique).as("mode must be unique").isTrue();
                yield bestValue;
            }
            case ELITE -> numbers.stream().mapToInt(Integer::intValue).max().orElseThrow()
                    - numbers.stream().mapToInt(Integer::intValue).min().orElseThrow();
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 246810L))
                    .isEqualTo(provider.create(difficulty, 246810L));
        }
    }

    @Test
    @DisplayName("answers are the true mean/median/mode/range of the shown numbers")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");
                List<Integer> numbers = tokens.subList(0, tokens.size() - 1).stream()
                        .map(Integer::parseInt)
                        .toList();

                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedOf(difficulty, numbers));
                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
