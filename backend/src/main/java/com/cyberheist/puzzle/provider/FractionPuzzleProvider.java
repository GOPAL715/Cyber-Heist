package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Fraction puzzles (Phase 48): simplify, compare, add.
 *
 * <p>EASY and MEDIUM ask for the lowest terms of an unreduced fraction
 * (built by scaling a coprime pair, so the simplification always has
 * somewhere to go), HARD compares two fractions cross-multiplied -
 * occasionally equal in disguise - and ELITE adds two proper fractions
 * and wants the sum reduced. Answers are re-derived from the seed on
 * submission like every family. Distractors are value-checked: a
 * fraction merely equal to the answer in unreduced dress (4/6 for 2/3)
 * is rejected by the generator, never offered, so no option is ever
 * right in spirit and wrong on the card.
 */
@Component
public class FractionPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.FRACTION;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> simplify(random, 12, 12, 6);
            case MEDIUM -> simplify(random, 20, 20, 9);
            case HARD -> compare(random);
            case ELITE -> add(random);
        };
    }

    private PuzzleChallenge simplify(Random random, int maxNumerator, int maxDenominator, int maxMultiplier) {
        int numerator;
        int denominator;
        do {
            numerator = 1 + random.nextInt(maxNumerator);
            denominator = 2 + random.nextInt(maxDenominator - 1);
        } while (gcd(numerator, denominator) != 1);
        int multiplier = 2 + random.nextInt(maxMultiplier - 1);

        String answer = numerator + "/" + denominator;
        List<String> options = fractionOptions(random, answer, numerator, denominator);
        return new PuzzleChallenge(
                PuzzleType.FRACTION,
                "Simplify",
                "Give the fraction in lowest terms.",
                List.of((numerator * multiplier) + "/" + (denominator * multiplier), "?"),
                options,
                answer);
    }

    private PuzzleChallenge compare(Random random) {
        int leftNumerator = 1 + random.nextInt(12);
        int leftDenominator = 2 + random.nextInt(11);
        int rightNumerator;
        int rightDenominator;
        if (random.nextInt(5) == 0) {
            int multiplier = 2 + random.nextInt(3);
            rightNumerator = leftNumerator * multiplier;
            rightDenominator = leftDenominator * multiplier;
        } else {
            do {
                rightNumerator = 1 + random.nextInt(12);
                rightDenominator = 2 + random.nextInt(11);
            } while (rightNumerator * leftDenominator == leftNumerator * rightDenominator);
        }

        String answer;
        int cross = leftNumerator * rightDenominator - rightNumerator * leftDenominator;
        if (cross == 0) {
            answer = "=";
        } else {
            answer = cross > 0 ? ">" : "<";
        }
        List<String> symbols = List.of(">", "<", "=");
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(
                random, answer, 3, guard -> symbols.get(random.nextInt(symbols.size())));

        return new PuzzleChallenge(
                PuzzleType.FRACTION,
                "Compare",
                "Is the first fraction greater (>), smaller (<), or equal (=) to the second?",
                List.of(leftNumerator + "/" + leftDenominator, rightNumerator + "/" + rightDenominator, "?"),
                options,
                answer);
    }

    private PuzzleChallenge add(Random random) {
        int leftDenominator = 2 + random.nextInt(11);
        int rightDenominator = 2 + random.nextInt(11);
        int leftNumerator = 1 + random.nextInt(leftDenominator - 1);
        int rightNumerator = 1 + random.nextInt(rightDenominator - 1);

        int numerator = leftNumerator * rightDenominator + rightNumerator * leftDenominator;
        int denominator = leftDenominator * rightDenominator;
        int divisor = gcd(numerator, denominator);
        numerator /= divisor;
        denominator /= divisor;

        String answer = numerator + "/" + denominator;
        List<String> options = fractionOptions(random, answer, numerator, denominator);
        return new PuzzleChallenge(
                PuzzleType.FRACTION,
                "Add fractions",
                "Add the fractions. Give the answer in lowest terms.",
                List.of(leftNumerator + "/" + leftDenominator + " + " + rightNumerator + "/" + rightDenominator, "?"),
                options,
                answer);
    }

    /** Random fractions that are never equal in value to the answer (cross-multiplication check). */
    private List<String> fractionOptions(Random random, String answer, int trueNumerator, int trueDenominator) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int numerator = 1 + random.nextInt(24);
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
