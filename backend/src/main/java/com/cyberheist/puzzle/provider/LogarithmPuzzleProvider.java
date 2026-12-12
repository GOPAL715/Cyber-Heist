package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Logarithm puzzles (Phase 63): name the exponent.
 *
 * <p>The shown value is a perfect power by construction - base and
 * exponent drawn first, the value multiplied out - so the logarithm
 * is always the drawn exponent, re-derived from the seed on
 * submission like every family. EASY stays with bases 2 and 3,
 * MEDIUM widens the base range, HARD reaches base 9, and ELITE runs
 * to base 12 with values in the billions, where a wrong magnitude
 * is obvious and the exact exponent is not. Distractors are
 * neighbouring exponents.
 */
@Component
public class LogarithmPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for exponent distractors. */
    private static final int[] DELTAS = {-3, -2, -1, 1, 2, 3};

    @Override
    public PuzzleType type() {
        return PuzzleType.LOGARITHMS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int base;
        int exponent;
        switch (difficulty) {
            case EASY -> {
                base = 2 + random.nextInt(4);
                exponent = 2 + random.nextInt(11);
            }
            case MEDIUM -> {
                base = 2 + random.nextInt(5);
                exponent = 2 + random.nextInt(11);
            }
            case HARD -> {
                base = 2 + random.nextInt(9);
                exponent = 2 + random.nextInt(8);
            }
            case ELITE -> {
                base = 2 + random.nextInt(13);
                exponent = 2 + random.nextInt(9);
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        long value = 1;
        for (int i = 0; i < exponent; i++) {
            value *= base;
        }
        String answer = Integer.toString(exponent);
        final int trueExponent = exponent;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueExponent + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });

        return new PuzzleChallenge(
                PuzzleType.LOGARITHMS,
                "Logarithms",
                "Work out the logarithm.",
                List.of("log" + base + "(" + value + ")", "?"),
                options,
                answer);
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
