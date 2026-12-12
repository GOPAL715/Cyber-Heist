package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Probability puzzles (Phase 76): the bag decides.
 *
 * <p>EASY and MEDIUM ask for one draw - red first, then any named
 * color - as a fraction in lowest terms. HARD draws twice with
 * replacement, where the events multiply and the square must be
 * reduced, and ELITE draws twice without replacement, where the
 * second draw's bag is not the first one's. Counts are drawn from
 * the seed and every answer re-derived on submission like every
 * family; distractors are value-checked fractions, never equal in
 * value to the answer under a different reduction.
 */
@Component
public class ProbabilityPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    private static final String[] COLOR_NAMES = {"red", "blue", "green"};

    @Override
    public PuzzleType type() {
        return PuzzleType.PROBABILITY;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int red = 1 + random.nextInt(9);
        int blue = 1 + random.nextInt(9);
        int green = 1 + random.nextInt(9);
        int total = red + blue + green;
        String bag = red + "R " + blue + "B " + green + "G";

        return switch (difficulty) {
            case EASY -> singleDraw(random, bag, "red", red, total);
            case MEDIUM -> {
                int colorIndex = random.nextInt(3);
                int[] counts = {red, blue, green};
                yield singleDraw(random, bag, COLOR_NAMES[colorIndex], counts[colorIndex], total);
            }
            case HARD -> {
                long numerator = (long) red * red;
                long denominator = (long) total * total;
                yield challenge(random, bag, numerator, denominator,
                        "Two counters are drawn with replacement. What is P(both red)?");
            }
            case ELITE -> {
                if (red < 2) {
                    red = 2;
                    total = red + blue + green;
                    bag = red + "R " + blue + "B " + green + "G";
                }
                long numerator = (long) red * (red - 1);
                long denominator = (long) total * (total - 1);
                yield challenge(random, bag, numerator, denominator,
                        "Two counters are drawn without replacement. What is P(both red)?");
            }
        };
    }

    private PuzzleChallenge singleDraw(Random random, String bag, String colorName, int count, int total) {
        return challenge(random, bag, count, total,
                "A counter is drawn at random. What is P(" + colorName + ")?");
    }

    private PuzzleChallenge challenge(Random random, String bag, long numerator, long denominator, String question) {
        long divisor = gcd(numerator, denominator);
        long reducedNumerator = numerator / divisor;
        long reducedDenominator = denominator / divisor;
        String answer = reducedNumerator + "/" + reducedDenominator;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidateNumerator = 1 + random.nextInt(24);
            long candidateDenominator = 2 + random.nextInt(24);
            if (candidateNumerator * reducedDenominator == reducedNumerator * candidateDenominator) {
                return null;
            }
            return candidateNumerator + "/" + candidateDenominator;
        });
        return new PuzzleChallenge(
                PuzzleType.PROBABILITY,
                "Probability",
                question,
                List.of(bag, "?"),
                options,
                answer);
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
