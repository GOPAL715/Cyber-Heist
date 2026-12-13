package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Ratio puzzles (Phase 111): scale a ratio and find the missing term.
 *
 * <p>The base ratio is drawn coprime (terms 2..6 on EASY up to
 * 2..20 on ELITE) and scaled by a whole factor, so the missing
 * term is always a whole number built by construction - either the
 * second term from a scaled first, or the first from a scaled
 * second. Answers are re-derived on submission like every family;
 * distractors nudge by a plausible slip.
 */
@Component
public class RatioPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -5, -2, -1, 1, 2, 5, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.RATIOS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int maxTerm;
        int maxScale;
        switch (difficulty) {
            case EASY -> {
                maxTerm = 6;
                maxScale = 5;
            }
            case MEDIUM -> {
                maxTerm = 9;
                maxScale = 9;
            }
            case HARD -> {
                maxTerm = 15;
                maxScale = 12;
            }
            case ELITE -> {
                maxTerm = 20;
                maxScale = 20;
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        int first;
        int second;
        do {
            first = 2 + random.nextInt(maxTerm - 1);
            second = 2 + random.nextInt(maxTerm - 1);
        } while (gcd(first, second) != 1);
        int scale = 2 + random.nextInt(maxScale - 1);

        boolean findSecond = random.nextBoolean();
        int answerValue = findSecond ? second * scale : first * scale;
        String secondToken = findSecond
                ? (first * scale) + " : ?"
                : "? : " + (second * scale);
        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = answerValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
        });

        return new PuzzleChallenge(
                PuzzleType.RATIOS,
                "Ratio scaling",
                "The quantities are in the same ratio. Find the missing term.",
                List.of(first + " : " + second, secondToken, "?"),
                options,
                answer);
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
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
