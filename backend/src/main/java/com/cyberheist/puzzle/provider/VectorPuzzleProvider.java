package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Vector puzzles (Phase 102): addition, dot products and magnitudes
 * on pairs of two-dimensional vectors.
 *
 * <p>EASY adds with single-digit components, MEDIUM takes dot
 * products to twelve, HARD hides the magnitude of a difference
 * inside a scaled Pythagorean triple (so the answer is always a
 * whole number built by construction), and ELITE runs dot products
 * at twenty-five, where the cross terms stop being guessable. All
 * answers are re-derived from the seed on submission like every
 * family; distractors perturb one component of a vector answer, or
 * nudge a scalar answer by a plausible slip. Zero vectors are
 * redrawn.
 */
@Component
public class VectorPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-25, -10, -5, -2, -1, 1, 2, 5, 10, 25};

    /** Right triangles with whole hypotenuses, for the magnitude questions. */
    private static final int[][] TRIPLES = {{3, 4, 5}, {5, 12, 13}, {6, 8, 10}, {8, 15, 17}, {9, 12, 15}};

    @Override
    public PuzzleType type() {
        return PuzzleType.VECTORS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> add(random, 9);
            case MEDIUM -> dot(random, 12);
            case HARD -> magnitudeOfDifference(random);
            case ELITE -> dot(random, 25);
        };
    }

    private PuzzleChallenge add(Random random, int maxComponent) {
        int[] a = drawVector(random, maxComponent);
        int[] b = drawVector(random, maxComponent);
        int real = a[0] + b[0];
        int imaginary = a[1] + b[1];
        String answer = point(real, imaginary);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidateReal = real;
            int candidateImaginary = imaginary;
            if (random.nextBoolean()) {
                candidateReal += DELTAS[random.nextInt(DELTAS.length)];
            } else {
                candidateImaginary += DELTAS[random.nextInt(DELTAS.length)];
            }
            return point(candidateReal, candidateImaginary);
        });
        return new PuzzleChallenge(
                PuzzleType.VECTORS,
                "Add vectors",
                "Add the vectors. Give the resulting vector.",
                List.of(point(a[0], a[1]), point(b[0], b[1]), "?"),
                options,
                answer);
    }

    private PuzzleChallenge dot(Random random, int maxComponent) {
        int[] a = drawVector(random, maxComponent);
        int[] b = drawVector(random, maxComponent);
        int answerValue = a[0] * b[0] + a[1] * b[1];
        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT,
                guard -> Integer.toString(answerValue + DELTAS[random.nextInt(DELTAS.length)]));
        return new PuzzleChallenge(
                PuzzleType.VECTORS,
                "Dot product",
                "Find the dot product of the vectors.",
                List.of(point(a[0], a[1]), point(b[0], b[1]), "?"),
                options,
                answer);
    }

    private PuzzleChallenge magnitudeOfDifference(Random random) {
        int[] triple = TRIPLES[random.nextInt(TRIPLES.length)];
        int scale = 1 + random.nextInt(3);
        int dx = triple[0] * scale * (random.nextBoolean() ? 1 : -1);
        int dy = triple[1] * scale * (random.nextBoolean() ? 1 : -1);
        if (random.nextBoolean()) {
            int swap = dx;
            dx = dy;
            dy = swap;
        }
        int[] a;
        int[] b;
        do {
            a = drawVector(random, 20);
            b = new int[]{a[0] - dx, a[1] - dy};
        } while (b[0] == 0 && b[1] == 0);
        int answerValue = triple[2] * scale;
        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT,
                guard -> Integer.toString(answerValue + DELTAS[random.nextInt(DELTAS.length)]));
        return new PuzzleChallenge(
                PuzzleType.VECTORS,
                "Magnitude of the difference",
                "Find the magnitude of the difference of the vectors.",
                List.of(point(a[0], a[1]), point(b[0], b[1]), "?"),
                options,
                answer);
    }

    private static int[] drawVector(Random random, int maxComponent) {
        int x;
        int y;
        do {
            x = random.nextInt(2 * maxComponent + 1) - maxComponent;
            y = random.nextInt(2 * maxComponent + 1) - maxComponent;
        } while (x == 0 && y == 0);
        return new int[]{x, y};
    }

    private static String point(int x, int y) {
        return "(" + x + ", " + y + ")";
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
