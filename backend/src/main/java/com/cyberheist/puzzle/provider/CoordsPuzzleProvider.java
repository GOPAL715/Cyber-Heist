package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Coordinate puzzles (Phase 40): a chain of points on a grid, each step
 * moving by the same vector. The player picks where the next point lands.
 *
 * <p>The vector and start are drawn from the seeded generator with the
 * whole chain (answer included) constrained inside the grid, so every
 * shown point and the answer are always on-grid and the rule is
 * recoverable from any two consecutive shown points. Distractors are
 * other in-grid points: reading the vector wrong lands on one of them,
 * guessing at random is the only way to miss by luck.
 */
@Component
public class CoordsPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Grid width/height, shown points, and the per-axis step range. */
    private record Shape(int grid, int shown, int minStep, int maxStep) {
    }

    @Override
    public PuzzleType type() {
        return PuzzleType.COORDS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        Shape shape = shapeFor(difficulty);

        // Draw a vector + start whose whole chain (shown points plus the
        // answer step) stays inside the grid. Bounded retries keep the
        // draw deterministic per seed.
        int dx = 0;
        int dy = 0;
        int startX = 0;
        int startY = 0;
        for (int attempt = 0; attempt < 64; attempt++) {
            dx = shape.minStep() + random.nextInt(shape.maxStep() - shape.minStep() + 1);
            dy = shape.minStep() + random.nextInt(shape.maxStep() - shape.minStep() + 1);
            if (dx == 0 && dy == 0) {
                continue;
            }
            int steps = shape.shown(); // shown transitions + the answer step
            int xLow = dx < 0 ? -dx * steps : 0;
            int xHigh = shape.grid() - 1 - (dx > 0 ? dx * steps : 0);
            int yLow = dy < 0 ? -dy * steps : 0;
            int yHigh = shape.grid() - 1 - (dy > 0 ? dy * steps : 0);
            if (xLow > xHigh || yLow > yHigh) {
                continue;
            }
            startX = xLow + random.nextInt(xHigh - xLow + 1);
            startY = yLow + random.nextInt(yHigh - yLow + 1);
            break;
        }
        if (dx == 0 && dy == 0) {
            // The ranges above always admit a step for the shipped shapes;
            // this is a guard rail, not an expected path.
            throw new IllegalStateException("No COORDS vector fit the grid for difficulty " + difficulty);
        }

        List<String> sequence = new ArrayList<>();
        int x = startX;
        int y = startY;
        for (int i = 0; i < shape.shown(); i++) {
            sequence.add(point(x, y));
            x += dx;
            y += dy;
        }
        String answer = point(x, y);
        sequence.add("?");

        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            String candidate = point(random.nextInt(shape.grid()), random.nextInt(shape.grid()));
            return candidate.equals(answer) ? null : candidate;
        });

        return new PuzzleChallenge(
                PuzzleType.COORDS,
                "Coordinate shift",
                "Each step moves by the same vector. Choose the next point.",
                sequence,
                options,
                answer);
    }

    private static String point(int x, int y) {
        return "(" + x + ", " + y + ")";
    }

    private static Shape shapeFor(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new Shape(5, 4, -1, 2);
            case MEDIUM -> new Shape(8, 5, -2, 3);
            case HARD -> new Shape(10, 6, -3, 3);
            case ELITE -> new Shape(12, 7, -3, 3);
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
