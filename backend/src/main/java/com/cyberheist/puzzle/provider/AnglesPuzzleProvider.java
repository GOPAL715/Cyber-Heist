package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Angle puzzles (Phase 67): degrees, radians, and the honest pi.
 *
 * <p>EASY and MEDIUM work the classic bearings both ways - degrees
 * to simplified pi fractions and back - where the reduction by the
 * gcd with 180 is the whole skill. HARD drops the fraction dress
 * for two-decimal radians, and ELITE inverts that, recovering whole
 * degrees from a rounded radian reading. Answers are re-derived
 * from the seed on submission like every family; distractors are
 * neighbouring bearings in the asked unit.
 */
@Component
public class AnglesPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for whole-degree distractors. */
    private static final int[] DEGREE_DELTAS = {-30, -15, -1, 1, 15, 30};

    /** Offsets for two-decimal radian distractors. */
    private static final double[] RADIAN_DELTAS = {-1.0, -0.1, 0.1, 1.0};

    /** The classic bearings whose radian forms are tidy pi fractions. */
    private static final int[] CLASSIC_DEGREES = {30, 45, 60, 90, 120, 135, 150, 180, 225, 270, 315, 360};

    @Override
    public PuzzleType type() {
        return PuzzleType.ANGLES;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> degreesToPiFraction(random);
            case MEDIUM -> piFractionToDegrees(random);
            case HARD -> degreesToDecimalRadians(random);
            case ELITE -> decimalRadiansToDegrees(random);
        };
    }

    private PuzzleChallenge degreesToPiFraction(Random random) {
        int degrees = CLASSIC_DEGREES[random.nextInt(CLASSIC_DEGREES.length)];
        String answer = piFraction(degrees);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = CLASSIC_DEGREES[random.nextInt(CLASSIC_DEGREES.length)];
            return candidate == degrees ? null : piFraction(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.ANGLES,
                "Degrees to radians",
                "Convert to radians as a fraction of pi.",
                List.of(degrees + "°", "?"),
                options,
                answer);
    }

    private PuzzleChallenge piFractionToDegrees(Random random) {
        int degrees = CLASSIC_DEGREES[random.nextInt(CLASSIC_DEGREES.length)];
        String answer = Integer.toString(degrees);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = degrees + DEGREE_DELTAS[random.nextInt(DEGREE_DELTAS.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.ANGLES,
                "Radians to degrees",
                "Convert to degrees.",
                List.of(piFraction(degrees), "?"),
                options,
                answer);
    }

    private PuzzleChallenge degreesToDecimalRadians(Random random) {
        int degrees = 5 * (1 + random.nextInt(71));
        double radians = degrees * Math.PI / 180;
        String answer = String.format("%.2frad", radians);
        List<String> options = decimalOptions(random, answer, radians);
        return new PuzzleChallenge(
                PuzzleType.ANGLES,
                "Degrees to decimal radians",
                "Convert to radians, to two decimal places.",
                List.of(degrees + "°", "?"),
                options,
                answer);
    }

    private PuzzleChallenge decimalRadiansToDegrees(Random random) {
        int degrees = 5 * (1 + random.nextInt(71));
        double radians = degrees * Math.PI / 180;
        String answer = Integer.toString(degrees);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = degrees + DEGREE_DELTAS[random.nextInt(DEGREE_DELTAS.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.ANGLES,
                "Decimal radians to degrees",
                "Convert to degrees. The radians were rounded to two decimals; recover the whole degrees.",
                List.of(String.format("%.2frad", radians), "?"),
                options,
                answer);
    }

    private List<String> decimalOptions(Random random, String answer, double trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            double candidate = trueValue + RADIAN_DELTAS[random.nextInt(RADIAN_DELTAS.length)];
            return candidate <= 0 ? null : String.format("%.2frad", candidate);
        });
    }

    /** Degrees as a simplified fraction of pi, e.g. 90 -> "π/2", 180 -> "π", 270 -> "3π/2". */
    private static String piFraction(int degrees) {
        int divisor = gcd(degrees, 180);
        int numerator = degrees / divisor;
        int denominator = 180 / divisor;
        if (denominator == 1) {
            return numerator == 1 ? "π" : numerator + "π";
        }
        return numerator == 1 ? "π/" + denominator : numerator + "π/" + denominator;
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
