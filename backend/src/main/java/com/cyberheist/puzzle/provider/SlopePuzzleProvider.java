package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Slope puzzles (Phase 87): rise over run between two points.
 *
 * <p>Every puzzle is built by answer, like the fraction family: a
 * reduced slope p/q is drawn (coprime, so the lowest-terms answer
 * always has somewhere to be), a start point is drawn, and the
 * second point is stepped along the slope by whole steps. EASY
 * keeps points in the first quadrant with small positive slopes,
 * MEDIUM admits signed slopes and coordinates, HARD widens both
 * and occasionally draws a perfectly flat line, and ELITE runs the
 * full range. The answer is re-derived from the seed on submission
 * like every family; distractors are value-checked by
 * cross-multiplication, so a fraction merely equal to the slope in
 * unreduced dress is never offered.
 */
@Component
public class SlopePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.SLOPE;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> build(random, 9, 4, 0, 12, 3, false, 0);
            case MEDIUM -> build(random, 12, 6, -12, 12, 4, true, 0);
            case HARD -> build(random, 15, 8, -20, 20, 5, true, 10);
            case ELITE -> build(random, 20, 10, -30, 30, 6, true, 8);
        };
    }

    private PuzzleChallenge build(Random random, int maxNumerator, int maxDenominator,
                                  int coordLow, int coordHigh, int maxSteps,
                                  boolean signed, int zeroDenominator) {
        boolean flat = zeroDenominator > 0 && random.nextInt(zeroDenominator) == 0;
        int numerator;
        int denominator = 1;
        if (flat) {
            numerator = 0;
        } else {
            int magnitude;
            do {
                magnitude = 1 + random.nextInt(maxNumerator);
                denominator = 1 + random.nextInt(maxDenominator);
            } while (gcd(magnitude, denominator) != 1);
            numerator = signed && random.nextBoolean() ? -magnitude : magnitude;
        }

        int x1 = coordLow + random.nextInt(coordHigh - coordLow + 1);
        int y1 = coordLow + random.nextInt(coordHigh - coordLow + 1);
        int steps = 1 + random.nextInt(maxSteps);
        int x2 = x1 + steps * denominator;
        int y2 = y1 + steps * numerator;

        String answer = numerator == 0 ? "0"
                : denominator == 1 ? Integer.toString(numerator)
                : numerator + "/" + denominator;
        List<String> options = slopeOptions(random, answer, numerator, denominator);

        return new PuzzleChallenge(
                PuzzleType.SLOPE,
                "Slope",
                "What is the slope of the line through the two points? Give it in lowest terms.",
                List.of("(" + x1 + ", " + y1 + ")", "(" + x2 + ", " + y2 + ")", "?"),
                options,
                answer);
    }

    /** Random signed fractions that are never equal in value to the slope. */
    private List<String> slopeOptions(Random random, String answer, int trueNumerator, int trueDenominator) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int numerator = 1 + random.nextInt(24);
            if (random.nextBoolean()) {
                numerator = -numerator;
            }
            int denominator = 2 + random.nextInt(24);
            if (numerator * trueDenominator == trueNumerator * denominator) {
                return null;
            }
            return numerator + "/" + denominator;
        });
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
