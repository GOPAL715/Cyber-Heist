package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Grid puzzles (Phase 42): the shortest route through a maze.
 *
 * <p>The grid is drawn from the seeded generator - obstacles scattered,
 * {@code S} and {@code T} placed - and accepted only when a breadth-first
 * search finds a route of at least the difficulty's minimum length, so
 * every shown maze is solvable and non-trivial. The answer is that BFS
 * length, re-derived from the seed on submission beside every other
 * family; the grid itself is the display, one row per token.
 * Distractors are neighbouring lengths: reading the maze well enough to
 * be off by one is the intended near-miss.
 */
@Component
public class GridPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Attempts are cheap and deterministic; solvability is near-certain well inside this bound. */
    private static final int MAX_ATTEMPTS = 256;

    /** Grid edge length, obstacle density, and the minimum acceptable route length. */
    private record Shape(int size, double obstacleDensity, int minSteps) {
    }

    @Override
    public PuzzleType type() {
        return PuzzleType.GRID;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        Shape shape = shapeFor(difficulty);

        char[][] grid = null;
        int shortest = -1;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && shortest < 0; attempt++) {
            grid = new char[shape.size()][shape.size()];
            for (int row = 0; row < shape.size(); row++) {
                for (int col = 0; col < shape.size(); col++) {
                    grid[row][col] = random.nextDouble() < shape.obstacleDensity() ? '#' : '.';
                }
            }
            int cells = shape.size() * shape.size();
            int start = random.nextInt(cells);
            int target = random.nextInt(cells);
            if (start == target) {
                continue;
            }
            int startRow = start / shape.size();
            int startCol = start % shape.size();
            int targetRow = target / shape.size();
            int targetCol = target % shape.size();
            grid[startRow][startCol] = 'S';
            grid[targetRow][targetCol] = 'T';
            int length = shortestPath(grid, startRow, startCol, targetRow, targetCol);
            if (length >= shape.minSteps()) {
                shortest = length;
            }
        }
        if (shortest < 0) {
            // The shipped shapes always admit a route well inside the attempt
            // bound; this is a guard rail, not an expected path.
            throw new IllegalStateException("No GRID route fit the shape for difficulty " + difficulty);
        }

        List<String> sequence = new ArrayList<>();
        for (char[] row : grid) {
            sequence.add(new String(row));
        }
        String answer = Integer.toString(shortest);
        final int answerLength = shortest;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = random.nextInt(7) - 3;
            if (delta == 0) {
                return null;
            }
            int candidate = answerLength + delta;
            return candidate <= 0 ? null : Integer.toString(candidate);
        });

        return new PuzzleChallenge(
                PuzzleType.GRID,
                "Shortest path",
                "Move up, down, left or right through '.' cells; '#' is blocked. How many steps from S to T on the shortest route?",
                sequence,
                options,
                answer);
    }

    /** Breadth-first shortest path length, or -1 when the target is walled off. */
    private static int shortestPath(char[][] grid, int startRow, int startCol, int targetRow, int targetCol) {
        int rows = grid.length;
        int cols = grid[0].length;
        int[][] distance = new int[rows][cols];
        for (int[] row : distance) {
            Arrays.fill(row, -1);
        }
        Queue<int[]> frontier = new ArrayDeque<>();
        distance[startRow][startCol] = 0;
        frontier.add(new int[]{startRow, startCol});
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        while (!frontier.isEmpty()) {
            int[] current = frontier.poll();
            if (current[0] == targetRow && current[1] == targetCol) {
                return distance[targetRow][targetCol];
            }
            for (int[] direction : directions) {
                int nextRow = current[0] + direction[0];
                int nextCol = current[1] + direction[1];
                if (nextRow < 0 || nextRow >= rows || nextCol < 0 || nextCol >= cols) {
                    continue;
                }
                if (grid[nextRow][nextCol] == '#' || distance[nextRow][nextCol] >= 0) {
                    continue;
                }
                distance[nextRow][nextCol] = distance[current[0]][current[1]] + 1;
                frontier.add(new int[]{nextRow, nextCol});
            }
        }
        return -1;
    }

    private static Shape shapeFor(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new Shape(4, 0.18, 4);
            case MEDIUM -> new Shape(5, 0.20, 6);
            case HARD -> new Shape(6, 0.22, 8);
            case ELITE -> new Shape(7, 0.25, 10);
        };
    }

    @Override
    public int timeLimitSeconds(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 120;
            case MEDIUM -> 150;
            case HARD -> 180;
            case ELITE -> 210;
        };
    }
}
