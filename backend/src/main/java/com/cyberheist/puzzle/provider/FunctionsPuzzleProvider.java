package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Function puzzles (Phase 70): evaluate, compose, invert.
 *
 * <p>EASY evaluates a linear f(x) at a shown x, MEDIUM a quadratic
 * where the squared term does the deciding, HARD composes f(g(x)) -
 * inner first, the order every slip gets backwards - and ELITE
 * inverts a linear f: given the output, recover the input. Draws
 * keep every answer a positive integer, built from the seed and
 * re-derived on submission like every family; distractors are
 * neighbouring integers.
 */
@Component
public class FunctionsPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for value distractors. */
    private static final int[] VALUE_DELTAS = {-100, -10, -1, 1, 10, 100};

    /** Offsets for inverse-mode distractors. */
    private static final int[] INDEX_DELTAS = {-2, -1, 1, 2};

    @Override
    public PuzzleType type() {
        return PuzzleType.FUNCTIONS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> evaluateLinear(random);
            case MEDIUM -> evaluateQuadratic(random);
            case HARD -> compose(random);
            case ELITE -> invertLinear(random);
        };
    }

    private PuzzleChallenge evaluateLinear(Random random) {
        int slope;
        int intercept;
        int x;
        long answer;
        do {
            slope = 2 + random.nextInt(8);
            intercept = random.nextInt(25) - 9;
            x = 2 + random.nextInt(11);
            answer = (long) slope * x + intercept;
        } while (answer < 1);
        return new PuzzleChallenge(
                PuzzleType.FUNCTIONS,
                "Evaluate f(x)",
                "Work out f(" + x + ").",
                List.of("f(x)=" + linear(slope, intercept), "x=" + x, "?"),
                numericOptions(random, answer, VALUE_DELTAS),
                Long.toString(answer));
    }

    private PuzzleChallenge evaluateQuadratic(Random random) {
        int a;
        int b;
        int c;
        int x;
        long answer;
        do {
            a = 1 + random.nextInt(3);
            b = random.nextInt(11) - 5;
            c = random.nextInt(15) - 5;
            x = 2 + random.nextInt(5);
            answer = (long) a * x * x + (long) b * x + c;
        } while (answer < 1);
        return new PuzzleChallenge(
                PuzzleType.FUNCTIONS,
                "Evaluate f(x)",
                "Work out f(" + x + ").",
                List.of("f(x)=" + quadratic(a, b, c), "x=" + x, "?"),
                numericOptions(random, answer, VALUE_DELTAS),
                Long.toString(answer));
    }

    private PuzzleChallenge compose(Random random) {
        int outerSlope;
        int outerIntercept;
        int innerIntercept;
        int x;
        long answer;
        do {
            outerSlope = 2 + random.nextInt(3);
            outerIntercept = random.nextInt(11) - 5;
            innerIntercept = random.nextInt(15) - 7;
            x = 2 + random.nextInt(9);
            long inner = (long) x + innerIntercept;
            answer = (long) outerSlope * inner + outerIntercept;
        } while (answer < 1);
        return new PuzzleChallenge(
                PuzzleType.FUNCTIONS,
                "Compose functions",
                "Work out f(g(" + x + ")).",
                List.of(
                        "f(x)=" + linear(outerSlope, outerIntercept),
                        "g(x)=" + linear(1, innerIntercept),
                        "x=" + x,
                        "?"),
                numericOptions(random, answer, VALUE_DELTAS),
                Long.toString(answer));
    }

    private PuzzleChallenge invertLinear(Random random) {
        int slope = 2 + random.nextInt(8);
        int intercept = random.nextInt(25) - 9;
        int x = 2 + random.nextInt(14);
        long y = (long) slope * x + intercept;
        String answer = Integer.toString(x);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = x + INDEX_DELTAS[random.nextInt(INDEX_DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.FUNCTIONS,
                "Invert f",
                "Find x.",
                List.of("f(x)=" + linear(slope, intercept), "f(x)=" + y, "?"),
                options,
                answer);
    }

    private List<String> numericOptions(Random random, long answerValue, int[] deltas) {
        String answer = Long.toString(answerValue);
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = answerValue + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : Long.toString(candidate);
        });
    }

    /** Linear expression: 1x collapses to x, zero intercept drops, signs join terms. */
    private static String linear(int slope, int intercept) {
        String term = slope == 1 ? "x" : slope + "x";
        if (intercept == 0) {
            return term;
        }
        return term + (intercept > 0 ? "+" + intercept : "" + intercept);
    }

    /** Quadratic expression with collapsed unit coefficients and signed joins. */
    private static String quadratic(int a, int b, int c) {
        StringBuilder out = new StringBuilder();
        out.append(a == 1 ? "x²" : a + "x²");
        if (b != 0) {
            out.append(b > 0 ? "+" : "").append(b == 1 ? "x" : b == -1 ? "-x" : b + "x");
        }
        if (c != 0) {
            out.append(c > 0 ? "+" : "").append(c);
        }
        return out.toString();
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
