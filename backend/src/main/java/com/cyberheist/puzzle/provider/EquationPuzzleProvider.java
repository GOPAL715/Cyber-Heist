package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Equation puzzles (Phase 47): solve for x.
 *
 * <p>The solution is drawn first and the constants derived from it, so
 * every shown equation has the same shape of answer - a positive
 * integer - and the provider re-derives that integer from the seed on
 * submission like every other family. EASY and MEDIUM are one-sided
 * ({@code ax + b = c}; MEDIUM lets {@code b} go negative), HARD and
 * ELITE put x on both sides, where rearranging - not just undoing -
 * is the work. Distractors are the neighbouring integers a slip in
 * the rearrangement produces.
 */
@Component
public class EquationPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.EQUATION;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        int coefficient;
        int rightCoefficient = 0;
        int x;
        int constant;

        switch (difficulty) {
            case EASY -> {
                coefficient = 2 + random.nextInt(5);
                x = 2 + random.nextInt(11);
                constant = 1 + random.nextInt(20);
            }
            case MEDIUM -> {
                coefficient = 3 + random.nextInt(10);
                x = 3 + random.nextInt(23);
                constant = signed(random, 30);
                if (coefficient * x + constant <= 0) {
                    constant = -constant;
                }
            }
            case HARD -> {
                coefficient = 4 + random.nextInt(12);
                rightCoefficient = 1 + random.nextInt(coefficient - 1);
                x = 4 + random.nextInt(27);
                constant = signed(random, 20);
            }
            case ELITE -> {
                coefficient = 10 + random.nextInt(21);
                rightCoefficient = 1 + random.nextInt(coefficient - 1);
                x = 10 + random.nextInt(51);
                constant = signed(random, 40);
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        int rightConstant = (coefficient - rightCoefficient) * x + constant;
        if (rightCoefficient > 0 && rightConstant == 0) {
            // A bare "cx" with no constant is fine to look at but ugly to
            // grade against; nudge the constant (and the answer's working)
            // by one so the right side always shows both terms.
            constant += 1;
            rightConstant += 1;
        }

        String equation = rightCoefficient == 0
                ? formatSide(coefficient, constant) + " = " + rightConstant
                : formatSide(coefficient, constant) + " = " + formatSide(rightCoefficient, rightConstant);
        String answer = Integer.toString(x);
        final int trueX = x;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            int candidate = trueX + delta;
            return candidate <= 0 ? null : Integer.toString(candidate);
        });

        return new PuzzleChallenge(
                PuzzleType.EQUATION,
                "Solve for x",
                "What value of x solves the equation?",
                List.of(equation, "?"),
                options,
                answer);
    }

    /** A non-zero signed magnitude up to {@code max}. */
    private static int signed(Random random, int max) {
        int magnitude = 1 + random.nextInt(max);
        return random.nextBoolean() ? -magnitude : magnitude;
    }

    /** One side of the equation, e.g. {@code 3x - 5}; a zero constant drops out. */
    private static String formatSide(int coefficient, int constant) {
        if (constant == 0) {
            return coefficient + "x";
        }
        return coefficient + "x" + (constant > 0 ? " + " + constant : " - " + (-constant));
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
