package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Factorial puzzles (Phase 65): products that escape linearly.
 *
 * <p>EASY adds a small tail to a small factorial, MEDIUM subtracts
 * one, HARD multiplies - where the factorial does the heavy lifting
 * and the tail is the disguise - and ELITE inverts the question:
 * given the value, name the n whose factorial it is. Values are
 * built by exact multiplication from the seed and re-derived on
 * submission like every family; distractors are neighbouring
 * integers in the answer's own units.
 */
@Component
public class FactorialPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for value distractors. */
    private static final int[] VALUE_DELTAS = {-1000, -100, -10, -1, 1, 10, 100, 1000};

    /** Offsets for exponent distractors in the inverse mode. */
    private static final int[] INDEX_DELTAS = {-2, -1, 1, 2};

    @Override
    public PuzzleType type() {
        return PuzzleType.FACTORIAL;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> {
                int n = 3 + random.nextInt(4);
                int tail = 1 + random.nextInt(20);
                yield forward(random, n + "! + " + tail, factorial(n) + tail, "Factorial plus");
            }
            case MEDIUM -> {
                int n = 4 + random.nextInt(5);
                long fact = factorial(n);
                int tail = 1 + random.nextInt((int) Math.min(50, fact - 1));
                yield forward(random, n + "! - " + tail, fact - tail, "Factorial minus");
            }
            case HARD -> {
                int n = 3 + random.nextInt(5);
                int multiplier = 2 + random.nextInt(8);
                yield forward(random, n + "! × " + multiplier, factorial(n) * multiplier, "Factorial times");
            }
            case ELITE -> inverse(random, 5 + random.nextInt(8));
        };
    }

    private PuzzleChallenge forward(Random random, String shown, long answerValue, String title) {
        String answer = Long.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = answerValue + VALUE_DELTAS[random.nextInt(VALUE_DELTAS.length)];
            return candidate <= 0 ? null : Long.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.FACTORIAL,
                title,
                "Work out the value.",
                List.of(shown, "?"),
                options,
                answer);
    }

    private PuzzleChallenge inverse(Random random, int n) {
        long value = factorial(n);
        String answer = Integer.toString(n);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = n + INDEX_DELTAS[random.nextInt(INDEX_DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.FACTORIAL,
                "Find the factorial",
                "Which factorial equals " + value + "? Give n.",
                List.of(Long.toString(value), "?"),
                options,
                answer);
    }

    private static long factorial(int n) {
        long result = 1;
        for (int i = 2; i <= n; i++) {
            result *= i;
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
