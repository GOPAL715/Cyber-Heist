package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Matrix puzzles (Phase 95): the determinant of a 2x2 matrix.
 *
 * <p>Entries are drawn per difficulty - EASY keeps them in single
 * digits either side of zero, ELITE runs to fifteen, where products
 * reach the hundreds and sign slips stop being survivable. The
 * determinant is built by exact multiplication and re-derived on
 * submission like every family; a fully zero row is redrawn so no
 * puzzle is trivially zero. Distractors are neighbouring integers
 * offset by a plausible slip - including sign errors, which the
 * offset across zero covers naturally.
 */
@Component
public class MatrixPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-25, -10, -5, -2, -1, 1, 2, 5, 10, 25};

    @Override
    public PuzzleType type() {
        return PuzzleType.MATRIX;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int maxEntry = switch (difficulty) {
            case EASY -> 3;
            case MEDIUM -> 6;
            case HARD -> 9;
            case ELITE -> 15;
        };

        int a;
        int b;
        int c;
        int d;
        do {
            a = random.nextInt(2 * maxEntry + 1) - maxEntry;
            b = random.nextInt(2 * maxEntry + 1) - maxEntry;
            c = random.nextInt(2 * maxEntry + 1) - maxEntry;
            d = random.nextInt(2 * maxEntry + 1) - maxEntry;
        } while ((a == 0 && b == 0) || (c == 0 && d == 0));

        int answerValue = a * d - b * c;
        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT,
                guard -> Integer.toString(answerValue + DELTAS[random.nextInt(DELTAS.length)]));

        return new PuzzleChallenge(
                PuzzleType.MATRIX,
                "Determinant",
                "Find the determinant of the 2x2 matrix.",
                List.of("[" + a + ", " + b + "]", "[" + c + ", " + d + "]", "?"),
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
