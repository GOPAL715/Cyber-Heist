package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Distance puzzles (Phase 72): measure between two points.
 *
 * <p>EASY asks along a grid line, where the answer is one coordinate
 * difference and nothing else. MEDIUM asks for the midpoint instead,
 * halves and all - the average that is not allowed to round. HARD
 * hides the hypothenuse in a scaled 3-4-5 triangle, and ELITE scales
 * the bigger triples (5-12-13, 8-15-17, 7-24-25) until the squared
 * sum stops being guessable. Points are drawn first and the second
 * point built from the drawn leg lengths, so every distance is exact
 * by construction and re-derived from the seed on submission like
 * every family.
 */
@Component
public class DistancePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for whole-unit distractors. */
    private static final int[] DELTAS = {-5, -2, -1, 1, 2, 5};

    @Override
    public PuzzleType type() {
        return PuzzleType.DISTANCE;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int x1 = -10 + random.nextInt(31);
        int y1 = -10 + random.nextInt(31);
        return switch (difficulty) {
            case EASY -> axisDistance(random, x1, y1);
            case MEDIUM -> midpoint(random, x1, y1);
            case HARD -> pythagorean(random, x1, y1, 3, 4, 5, 1 + random.nextInt(8));
            case ELITE -> largeTriple(random, x1, y1);
        };
    }

    private PuzzleChallenge axisDistance(Random random, int x1, int y1) {
        int span = 1 + random.nextInt(20);
        int x2 = random.nextBoolean() ? x1 + span : x1 - span;
        int distance = span;
        String answer = Integer.toString(distance);
        return new PuzzleChallenge(
                PuzzleType.DISTANCE,
                "Distance along the grid",
                "What is the distance between the points?",
                List.of(point(x1, y1), point(x2, y1), "?"),
                numericOptions(random, answer, distance),
                answer);
    }

    private PuzzleChallenge midpoint(Random random, int x1, int y1) {
        int x2 = x1 + (random.nextInt(41) - 20);
        int y2 = y1 + (random.nextInt(41) - 20);
        String answer = midpointPoint(x1 + x2, y1 + y2);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int variant = random.nextInt(4);
            int shiftedSumX = x1 + x2 + (variant == 0 ? 2 : variant == 2 ? -2 : 0);
            int shiftedSumY = y1 + y2 + (variant == 1 ? 2 : variant == 3 ? -2 : 0);
            return midpointPoint(shiftedSumX, shiftedSumY);
        });
        return new PuzzleChallenge(
                PuzzleType.DISTANCE,
                "Midpoint",
                "What is the midpoint of the two points?",
                List.of(point(x1, y1), point(x2, y2), "?"),
                options,
                answer);
    }

    private PuzzleChallenge pythagorean(Random random, int x1, int y1, int legA, int legB, int hypotenuse, int scale) {
        int dx = legA * scale;
        int dy = legB * scale;
        if (random.nextBoolean()) {
            int swap = dx;
            dx = dy;
            dy = swap;
        }
        if (random.nextBoolean()) {
            dx = -dx;
        }
        if (random.nextBoolean()) {
            dy = -dy;
        }
        int distance = hypotenuse * scale;
        String answer = Integer.toString(distance);
        return new PuzzleChallenge(
                PuzzleType.DISTANCE,
                "Distance between points",
                "What is the distance between the points?",
                List.of(point(x1, y1), point(x1 + dx, y1 + dy), "?"),
                numericOptions(random, answer, distance),
                answer);
    }

    private PuzzleChallenge largeTriple(Random random, int x1, int y1) {
        int[][] triples = {{5, 12, 13}, {8, 15, 17}, {7, 24, 25}};
        int[] triple = triples[random.nextInt(triples.length)];
        int scale = 1 + random.nextInt(6);
        return pythagorean(random, x1, y1, triple[0], triple[1], triple[2], scale);
    }

    private List<String> numericOptions(Random random, String answer, int trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
    }

    private static String point(int x, int y) {
        return "(" + x + ", " + y + ")";
    }

    /** Midpoint from doubled coordinates: integers stay plain, odd sums render as .5. */
    private static String midpointPoint(int sumX, int sumY) {
        return "(" + formatHalf(sumX) + ", " + formatHalf(sumY) + ")";
    }

    private static String formatHalf(int doubled) {
        if (doubled % 2 == 0) {
            return Integer.toString(doubled / 2);
        }
        // Odd doubled coordinate: render as a .5 decimal, sign-aware.
        int magnitude = Math.abs(doubled);
        String body = (magnitude / 2) + ".5";
        return doubled < 0 ? "-" + body : body;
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
