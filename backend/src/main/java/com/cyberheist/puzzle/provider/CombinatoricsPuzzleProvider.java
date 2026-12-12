package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Combinatorics puzzles (Phase 57): count the arrangements.
 *
 * <p>EASY counts permutations of a small set, MEDIUM combinations -
 * the ordered/unordered distinction is the lesson - HARD scales the
 * combinations up, and ELITE returns to permutations large enough
 * that enumerating them by hand is hopeless and the falling product
 * is the only sane path. Counts are built by exact integer products
 * from the seed and re-derived on submission like every family;
 * distractors are neighbouring integers, the counts a slip in the
 * product or a forgotten division by r! produces.
 */
@Component
public class CombinatoricsPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-100, -10, -1, 1, 10, 100};

    @Override
    public PuzzleType type() {
        return PuzzleType.COMBINATORICS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> {
                int n = 4 + random.nextInt(9);
                int r = 2 + random.nextInt(Math.min(4, n - 2));
                yield permutations(random, n, r);
            }
            case MEDIUM -> {
                int n = 6 + random.nextInt(11);
                int r = 2 + random.nextInt(Math.min(5, n - 2));
                yield combinations(random, n, r);
            }
            case HARD -> combinations(random, 13 + random.nextInt(12), 3 + random.nextInt(6));
            case ELITE -> {
                int n = 7 + random.nextInt(8);
                int r = 3 + random.nextInt(Math.min(5, n - 2));
                yield permutations(random, n, r);
            }
        };
    }

    private PuzzleChallenge permutations(Random random, int n, int r) {
        long value = falling(n, r);
        String answer = Long.toString(value);
        return new PuzzleChallenge(
                PuzzleType.COMBINATORICS,
                "Permutations",
                "In how many ordered arrangements?",
                List.of("P(" + n + "," + r + ")", "?"),
                numericOptions(random, answer, value),
                answer);
    }

    private PuzzleChallenge combinations(Random random, int n, int r) {
        long value = falling(n, r) / factorial(r);
        String answer = Long.toString(value);
        return new PuzzleChallenge(
                PuzzleType.COMBINATORICS,
                "Combinations",
                "In how many combinations (order does not matter)?",
                List.of("C(" + n + "," + r + ")", "?"),
                numericOptions(random, answer, value),
                answer);
    }

    private List<String> numericOptions(Random random, String answer, long trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : Long.toString(candidate);
        });
    }

    /** n * (n-1) * ... * (n-r+1), exact integer arithmetic. */
    private static long falling(int n, int r) {
        long result = 1;
        for (int i = 0; i < r; i++) {
            result *= (n - i);
        }
        return result;
    }

    private static long factorial(int r) {
        long result = 1;
        for (int i = 2; i <= r; i++) {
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
