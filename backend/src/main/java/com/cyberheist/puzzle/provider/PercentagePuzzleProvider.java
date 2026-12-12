package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Percentage puzzles (Phase 50): the four directions of percent work.
 *
 * <p>EASY writes a percent as a simplified fraction, MEDIUM finds a
 * percent of a number, HARD computes the signed percentage change
 * between two prices, and ELITE runs a change backwards to the
 * original price - the direction where most wrong answers are born.
 * Numbers are drawn so every answer is exact (whole percents, whole
 * results) and re-derived from the seed on submission like every
 * family; distractors are neighbouring values in the answer's own
 * units, value-checked so no option is right in a different dress.
 */
@Component
public class PercentagePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    private static final int[] SIMPLE_PERCENTS = {5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 60, 70, 75, 80, 90};
    private static final int[] OF_PERCENTS = {10, 20, 25, 30, 40, 50, 60, 75, 80};
    private static final int[] CHANGE_MAGNITUDES = {10, 20, 25, 30, 40, 50, 60, 75, 100};
    private static final int[] NUMERIC_DELTAS = {-10, -5, -2, -1, 1, 2, 5, 10};
    private static final int[] REVERSE_DELTAS = {-20, -10, -5, -1, 1, 5, 10, 20};

    @Override
    public PuzzleType type() {
        return PuzzleType.PERCENTAGE;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> percentToFraction(random);
            case MEDIUM -> percentOf(random);
            case HARD -> percentChange(random);
            case ELITE -> reversePercent(random);
        };
    }

    private PuzzleChallenge percentToFraction(Random random) {
        int percent = SIMPLE_PERCENTS[random.nextInt(SIMPLE_PERCENTS.length)];
        int divisor = gcd(percent, 100);
        int numerator = percent / divisor;
        int denominator = 100 / divisor;
        String answer = numerator + "/" + denominator;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidateNumerator = 1 + random.nextInt(24);
            int candidateDenominator = 2 + random.nextInt(24);
            if (candidateNumerator * denominator == numerator * candidateDenominator) {
                return null;
            }
            return candidateNumerator + "/" + candidateDenominator;
        });
        return new PuzzleChallenge(
                PuzzleType.PERCENTAGE,
                "Percent to fraction",
                "Write the percentage as a fraction in lowest terms.",
                List.of(percent + "%", "?"),
                options,
                answer);
    }

    private PuzzleChallenge percentOf(Random random) {
        int percent;
        int result;
        int base;
        do {
            percent = OF_PERCENTS[random.nextInt(OF_PERCENTS.length)];
            result = 5 + random.nextInt(116);
        } while (result * 100 % percent != 0);
        base = result * 100 / percent;

        String answer = Integer.toString(result);
        List<String> options = numericOptions(random, answer, result, NUMERIC_DELTAS);
        return new PuzzleChallenge(
                PuzzleType.PERCENTAGE,
                "Percentage of",
                "Work out the percentage of the number.",
                List.of(percent + "% of " + base, "?"),
                options,
                answer);
    }

    private PuzzleChallenge percentChange(Random random) {
        int start = 20 * (1 + random.nextInt(21));
        int change = signedChange(random);
        int end = start * (100 + change) / 100;
        String answer = String.format("%+d%%", change);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = signedChange(random);
            return candidate == change ? null : String.format("%+d%%", candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.PERCENTAGE,
                "Percentage change",
                "What is the percentage change from the first price to the second? Give a signed percent (e.g. +25% or -10%).",
                List.of(Integer.toString(start), Integer.toString(end), "?"),
                options,
                answer);
    }

    private PuzzleChallenge reversePercent(Random random) {
        int original = 20 * (1 + random.nextInt(21));
        int change = signedChange(random);
        if (change == -100) {
            // A 100% drop lands every original at zero, so the reverse
            // question would have no unique answer; play it as doubling.
            change = 100;
        }
        int changed = original * (100 + change) / 100;
        String answer = Integer.toString(original);
        List<String> options = numericOptions(random, answer, original, REVERSE_DELTAS);
        return new PuzzleChallenge(
                PuzzleType.PERCENTAGE,
                "Reverse percentage",
                "The price changed by the signed percentage shown. What was the original price?",
                List.of(Integer.toString(changed), String.format("%+d%%", change), "?"),
                options,
                answer);
    }

    private static int signedChange(Random random) {
        int magnitude = CHANGE_MAGNITUDES[random.nextInt(CHANGE_MAGNITUDES.length)];
        return random.nextBoolean() ? -magnitude : magnitude;
    }

    private List<String> numericOptions(Random random, String answer, int trueValue, int[] deltas) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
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
