package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Power puzzles (Phase 55): compute them forwards, invert them back.
 *
 * <p>EASY and MEDIUM ask for a power's value - small bases first,
 * then wider ones where the answer runs to six figures and a guessed
 * magnitude is the usual failure. HARD and ELITE invert the question:
 * given the value, name the exponent, for base 2 and then for 3 or 5,
 * where the gaps between successive powers are wide enough that only
 * the true one fits. Values are built by repeated multiplication
 * from the seed and re-derived on submission like every family;
 * distractors are neighbouring integers in the answer's own units.
 */
@Component
public class PowersPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for value distractors. */
    private static final int[] VALUE_DELTAS = {-100, -10, -1, 1, 10, 100};

    /** Offsets for exponent distractors. */
    private static final int[] EXPONENT_DELTAS = {-3, -2, -1, 1, 2, 3};

    @Override
    public PuzzleType type() {
        return PuzzleType.POWERS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> forward(random, 2 + random.nextInt(11), 2 + random.nextInt(6));
            case MEDIUM -> forward(random, 2 + random.nextInt(14), 2 + random.nextInt(7));
            case HARD -> reverse(random, 2, 5 + random.nextInt(20));
            case ELITE -> reverse(random, random.nextBoolean() ? 3 : 5, 4 + random.nextInt(7));
        };
    }

    private PuzzleChallenge forward(Random random, int base, int exponent) {
        long value = power(base, exponent);
        String answer = Long.toString(value);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = value + VALUE_DELTAS[random.nextInt(VALUE_DELTAS.length)];
            return candidate <= 0 ? null : Long.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.POWERS,
                "Work out the power",
                "Work out the value of the power.",
                List.of(base + "^" + exponent, "?"),
                options,
                answer);
    }

    private PuzzleChallenge reverse(Random random, int base, int exponent) {
        long value = power(base, exponent);
        String answer = Integer.toString(exponent);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = exponent + EXPONENT_DELTAS[random.nextInt(EXPONENT_DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.POWERS,
                "Find the exponent",
                base + " to the power of what equals " + value + "?",
                List.of(Long.toString(value), "?"),
                options,
                answer);
    }

    private static long power(int base, int exponent) {
        long result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= base;
        }
        return result;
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
