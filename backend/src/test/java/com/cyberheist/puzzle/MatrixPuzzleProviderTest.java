package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.MatrixPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MatrixPuzzleProviderTest {

    private static final Pattern ROW = Pattern.compile("^\\[(-?\\d+), (-?\\d+)\\]$");

    private final MatrixPuzzleProvider provider = new MatrixPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 3407L))
                    .isEqualTo(provider.create(difficulty, 3407L));
        }
    }

    @Test
    @DisplayName("the answer is a*d - b*c for the shown matrix, never a zero row")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                int[] top = row(challenge.sequence().get(0));
                int[] bottom = row(challenge.sequence().get(1));
                assertThat(top).as(where + " top row must not be all zero").isNotEqualTo(new int[]{0, 0});
                assertThat(bottom).as(where + " bottom row must not be all zero").isNotEqualTo(new int[]{0, 0});

                int expected = top[0] * bottom[1] - top[1] * bottom[0];
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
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

    private static int[] row(String token) {
        Matcher matcher = ROW.matcher(token);
        if (!matcher.matches()) {
            throw new AssertionError("not a matrix row token: " + token);
        }
        return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))};
    }
}
