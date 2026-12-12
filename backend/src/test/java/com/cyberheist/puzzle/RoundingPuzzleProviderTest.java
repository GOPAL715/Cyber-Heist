package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.RoundingPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoundingPuzzleProviderTest {

    private final RoundingPuzzleProvider provider = new RoundingPuzzleProvider();

    private static String formatTenths(int tenths) {
        return (tenths / 10) + "." + (tenths % 10);
    }

    /** The test's own half-up rounding, place by place. */
    private static String expectedOf(MissionDifficulty difficulty, String shown) {
        return switch (difficulty) {
            case EASY -> {
                int value = Integer.parseInt(shown);
                yield ((value + 5) / 10) * 10 + "";
            }
            case MEDIUM -> {
                int value = Integer.parseInt(shown);
                yield ((value + 50) / 100) * 100 + "";
            }
            case HARD -> {
                int hundredths = (int) Math.round(Double.parseDouble(shown) * 100);
                yield formatTenths((hundredths + 5) / 10);
            }
            case ELITE -> {
                int value = Integer.parseInt(shown);
                yield ((value + 500) / 1000) * 1000 + "";
            }
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 555000L))
                    .isEqualTo(provider.create(difficulty, 555000L));
        }
    }

    @Test
    @DisplayName("answers are the true half-up roundings at the asked place")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                assertThat(challenge.expectedAnswer())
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
