package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.CoordsPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoordsPuzzleProviderTest {

    private final CoordsPuzzleProvider provider = new CoordsPuzzleProvider();

    private static int[] parse(String token) {
        String cleaned = token.replace("(", "").replace(")", "");
        String[] parts = cleaned.split(",");
        return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 31337L))
                    .isEqualTo(provider.create(difficulty, 31337L));
        }
    }

    @Test
    @DisplayName("every step uses one vector, the answer extends it, and exactly one option fits")
    void constantVectorChains() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                List<String> shown = challenge.sequence();
                assertThat(shown.get(shown.size() - 1)).as("seed %d %s", seed, difficulty).isEqualTo("?");

                int grid = switch (difficulty) {
                    case EASY -> 5;
                    case MEDIUM -> 8;
                    case HARD -> 10;
                    case ELITE -> 12;
                };
                int[][] points = shown.subList(0, shown.size() - 1).stream()
                        .map(CoordsPuzzleProviderTest::parse)
                        .toArray(int[][]::new);
                int dx = points[1][0] - points[0][0];
                int dy = points[1][1] - points[0][1];
                assertThat(dx != 0 || dy != 0).as("seed %d %s vector must move", seed, difficulty).isTrue();
                for (int i = 1; i < points.length; i++) {
                    assertThat(points[i][0] - points[i - 1][0]).isEqualTo(dx);
                    assertThat(points[i][1] - points[i - 1][1]).isEqualTo(dy);
                }
                int[] answer = parse(challenge.expectedAnswer());
                int[] last = points[points.length - 1];
                assertThat(answer[0]).isEqualTo(last[0] + dx);
                assertThat(answer[1]).isEqualTo(last[1] + dy);
                for (int[] p : points) {
                    assertThat(p[0]).isBetween(0, grid - 1);
                    assertThat(p[1]).isBetween(0, grid - 1);
                }
                assertThat(answer[0]).isBetween(0, grid - 1);
                assertThat(answer[1]).isBetween(0, grid - 1);

                assertThat(new HashSet<>(challenge.options())).as("seed %d %s", seed, difficulty)
                        .hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as("seed %d %s must offer the answer exactly once", seed, difficulty)
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
