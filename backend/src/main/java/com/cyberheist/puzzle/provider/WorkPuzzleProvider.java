package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Work puzzles (Phase 108): combined rates finishing one job.
 *
 * <p>EASY pairs two workers whose finishing times conspire to a
 * whole number of hours together, MEDIUM lets the answer be the
 * reduced fraction it honestly is, and HARD/ELITE put a third
 * worker on the job - where the rate sum, not the hours, is what
 * must be added. Times are exact rationals built by integer
 * arithmetic and re-derived on submission like every family;
 * distractors nudge the true time by a plausible slip. No worker
 * is handed a zero-hour shift.
 */
@Component
public class WorkPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Value nudges a plausible slip lands on, as [numerator, denominator]. */
    private static final int[][] DELTAS = {{1, 2}, {1, 1}, {2, 1}, {5, 1}};

    @Override
    public PuzzleType type() {
        return PuzzleType.WORK;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();

        List<Integer> hours = new ArrayList<>();
        switch (difficulty) {
            case EASY -> {
                int a;
                int b;
                // Redrawn until the combined time is a whole number of hours.
                do {
                    a = 2 + random.nextInt(11);
                    b = 2 + random.nextInt(11);
                } while ((a * b) % (a + b) != 0);
                hours.add(a);
                hours.add(b);
            }
            case MEDIUM -> {
                hours.add(2 + random.nextInt(19));
                hours.add(2 + random.nextInt(19));
            }
            case HARD -> {
                for (int i = 0; i < 3; i++) {
                    hours.add(2 + random.nextInt(14));
                }
            }
            case ELITE -> {
                for (int i = 0; i < 3; i++) {
                    hours.add(2 + random.nextInt(29));
                }
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        // Combined rate sum(1/xi) as an exact reduced fraction; time is its reciprocal.
        long rateNumerator = 0;
        long rateDenominator = 1;
        for (int h : hours) {
            rateNumerator = rateNumerator * h + rateDenominator;
            rateDenominator = rateDenominator * h;
            long divisor = gcd(rateNumerator, rateDenominator);
            rateNumerator /= divisor;
            rateDenominator /= divisor;
        }
        long timeNumerator = rateDenominator;
        long timeDenominator = rateNumerator;

        String answer = format(timeNumerator, timeDenominator);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int[] delta = DELTAS[random.nextInt(DELTAS.length)];
            long sign = random.nextBoolean() ? 1 : -1;
            long candidateNumerator = timeNumerator * delta[1] + sign * delta[0] * timeDenominator;
            long candidateDenominator = timeDenominator * delta[1];
            if (candidateNumerator <= 0) {
                return null;
            }
            long divisor = gcd(candidateNumerator, candidateDenominator);
            return format(candidateNumerator / divisor, candidateDenominator / divisor);
        });

        List<String> tokens = new ArrayList<>();
        char label = 'A';
        for (int h : hours) {
            tokens.add(label++ + ": " + h + " hours");
        }
        tokens.add("?");

        return new PuzzleChallenge(
                PuzzleType.WORK,
                "Combined work",
                "Working together at their own rates, how many hours will they take to finish?",
                tokens,
                options,
                answer);
    }

    /** Canonical dressing: a bare integer when whole, else the reduced fraction. */
    static String format(long numerator, long denominator) {
        long divisor = gcd(numerator, denominator);
        long n = numerator / divisor;
        long d = denominator / divisor;
        return d == 1 ? Long.toString(n) : n + "/" + d;
    }

    private static long gcd(long a, long b) {
        while (b != 0) {
            long remainder = a % b;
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
