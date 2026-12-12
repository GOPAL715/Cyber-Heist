package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Root puzzles (Phase 62): dig the perfect power back out.
 *
 * <p>EASY and MEDIUM ask for square roots - small ones first, then
 * squares in the thousands where the root has to be estimated before
 * it is known. HARD and ELITE switch to cube roots, where the gaps
 * between successive cubes are wide enough that only the true root
 * fits. The root is drawn first and the shown power built from it,
 * so every shown number is a perfect power by construction and the
 * answer is re-derived from the seed on submission like every
 * family; distractors are neighbouring integers.
 */
@Component
public class RootsPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible misreading lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.ROOTS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> root(random, 2, 2 + random.nextInt(28));
            case MEDIUM -> root(random, 2, 16 + random.nextInt(65));
            case HARD -> root(random, 3, 2 + random.nextInt(22));
            case ELITE -> root(random, 3, 12 + random.nextInt(29));
        };
    }

    private PuzzleChallenge root(Random random, int degree, int value) {
        long power = 1;
        for (int i = 0; i < degree; i++) {
            power *= value;
        }
        String answer = Integer.toString(value);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = value + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
        String symbol = degree == 2 ? "√" : "∛";
        String name = degree == 2 ? "square root" : "cube root";
        return new PuzzleChallenge(
                PuzzleType.ROOTS,
                degree == 2 ? "Square root" : "Cube root",
                "What is the " + name + "?",
                List.of(symbol + power, "?"),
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
