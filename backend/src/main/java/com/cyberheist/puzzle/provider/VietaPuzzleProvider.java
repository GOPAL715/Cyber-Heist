package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Vieta puzzles (Phase 79): the aggregates of the roots.
 *
 * <p>Every shown equation is a monic quadratic built by expanding
 * (x - r1)(x - r2) from two drawn roots, so the coefficients the
 * player sees are exactly the symmetric sums Vieta's formulas name.
 * EASY asks for the sum of the roots, MEDIUM for their product,
 * HARD mixes signed roots where the signs do the deciding, and
 * ELITE gives one root and asks for the other. Answers are exact
 * integers re-derived from the seed on submission like every
 * family; distractors are neighbouring integers.
 */
@Component
public class VietaPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.VIETA;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> {
                int r1 = 1 + random.nextInt(12);
                int r2 = distinctPositive(random, r1);
                yield aggregate(random, r1, r2, true);
            }
            case MEDIUM -> {
                int r1 = 1 + random.nextInt(12);
                int r2 = distinctPositive(random, r1);
                yield aggregate(random, r1, r2, false);
            }
            case HARD -> {
                int r1 = signedRoot(random);
                int r2 = distinctSigned(random, r1);
                yield aggregate(random, r1, r2, true);
            }
            case ELITE -> {
                int given = signedRoot(random);
                int other = distinctSigned(random, given);
                yield otherRoot(random, given, other);
            }
        };
    }

    private PuzzleChallenge aggregate(Random random, int r1, int r2, boolean sum) {
        int b = -(r1 + r2);
        int c = r1 * r2;
        int answerValue = sum ? r1 + r2 : c;
        String answer = Integer.toString(answerValue);
        return new PuzzleChallenge(
                PuzzleType.VIETA,
                sum ? "Sum of roots" : "Product of roots",
                sum ? "What is the sum of the roots?" : "What is the product of the roots?",
                List.of(equation(b, c), "?"),
                numericOptions(random, answer, answerValue),
                answer);
    }

    private PuzzleChallenge otherRoot(Random random, int given, int other) {
        int b = -(given + other);
        int c = given * other;
        String answer = Integer.toString(other);
        return new PuzzleChallenge(
                PuzzleType.VIETA,
                "The other root",
                "One root is x = " + given + ". What is the other root?",
                List.of(equation(b, c), "x=" + given, "?"),
                numericOptions(random, answer, other),
                answer);
    }

    private List<String> numericOptions(Random random, String answer, int trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return Integer.toString(candidate);
        });
    }

    /** A positive root, distinct from the given one. */
    private static int distinctPositive(Random random, int other) {
        int candidate;
        do {
            candidate = 1 + random.nextInt(12);
        } while (candidate == other);
        return candidate;
    }

    /** A signed non-zero root in [-9, 12]. */
    private static int signedRoot(Random random) {
        int candidate;
        do {
            candidate = -9 + random.nextInt(22);
        } while (candidate == 0);
        return candidate;
    }

    private static int distinctSigned(Random random, int other) {
        int candidate;
        do {
            candidate = signedRoot(random);
        } while (candidate == other);
        return candidate;
    }

    /** Monic quadratic equation: "x² - 5x + 6 = 0", unit coefficients collapsed. */
    private static String equation(int b, int c) {
        StringBuilder out = new StringBuilder("x²");
        if (b == 1) {
            out.append("+x");
        } else if (b == -1) {
            out.append("-x");
        } else if (b > 0) {
            out.append("+").append(b).append("x");
        } else if (b < 0) {
            out.append(b).append("x");
        }
        if (c > 0) {
            out.append("+").append(c);
        } else if (c < 0) {
            out.append(c);
        }
        return out.append(" = 0").toString();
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
