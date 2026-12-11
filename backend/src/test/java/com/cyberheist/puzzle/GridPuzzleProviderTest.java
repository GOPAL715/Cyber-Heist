package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.GridPuzzleProvider;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GridPuzzleProviderTest {

    private final GridPuzzleProvider provider = new GridPuzzleProvider();

    /** An independent BFS over the shown rows: the yardstick the answer must match. */
    private static int shortestRoute(List<String> rows) {
        int height = rows.size();
        int width = rows.get(0).length();
        int[] start = null;
        int[] target = null;
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                char cell = rows.get(r).charAt(c);
                if (cell == 'S') {
                    start = new int[]{r, c};
                } else if (cell == 'T') {
                    target = new int[]{r, c};
                }
            }
        }
        assertThat(start).as("grid must show an S").isNotNull();
        assertThat(target).as("grid must show a T").isNotNull();

        int[][] distance = new int[height][width];
        for (int[] row : distance) {
            java.util.Arrays.fill(row, -1);
        }
        Queue<int[]> frontier = new ArrayDeque<>();
        distance[start[0]][start[1]] = 0;
        frontier.add(start);
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        while (!frontier.isEmpty()) {
            int[] current = frontier.poll();
            for (int[] direction : directions) {
                int nr = current[0] + direction[0];
                int nc = current[1] + direction[1];
                if (nr < 0 || nr >= height || nc < 0 || nc >= width) {
                    continue;
                }
                if (rows.get(nr).charAt(nc) == '#' || distance[nr][nc] >= 0) {
                    continue;
                }
                distance[nr][nc] = distance[current[0]][current[1]] + 1;
                frontier.add(new int[]{nr, nc});
            }
        }
        return distance[target[0]][target[1]];
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 424242L))
                    .isEqualTo(provider.create(difficulty, 424242L));
        }
    }

    @Test
    @DisplayName("the answer is the true shortest route, at least the difficulty minimum")
    void answersAreShortestRoutes() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                int size = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 5;
                    case HARD -> 6;
                    case ELITE -> 7;
                };
                int minSteps = switch (difficulty) {
                    case EASY -> 4;
                    case MEDIUM -> 6;
                    case HARD -> 8;
                    case ELITE -> 10;
                };
                List<String> rows = challenge.sequence();
                assertThat(rows).as(where).hasSize(size);
                for (String row : rows) {
                    assertThat(row).as(where).hasSize(size);
                    assertThat(row.chars().allMatch(ch -> ch == '.' || ch == '#' || ch == 'S' || ch == 'T'))
                            .as(where).isTrue();
                }
                assertThat(rows.stream().mapToLong(row -> row.chars().filter(ch -> ch == 'S').count()).sum())
                        .as(where).isEqualTo(1);
                assertThat(rows.stream().mapToLong(row -> row.chars().filter(ch -> ch == 'T').count()).sum())
                        .as(where).isEqualTo(1);

                int expected = shortestRoute(rows);
                assertThat(expected).as(where + " must be solvable").isGreaterThanOrEqualTo(minSteps);
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where).isEqualTo(expected);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
