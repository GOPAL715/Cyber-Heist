package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Volume puzzles (Phase 59): milliliters, liters, cubic meters, gallons.
 *
 * <p>EASY scales milliliters to liters and MEDIUM back again - exact
 * thousands both ways. HARD runs liters up to cubic meters in half
 * steps, the factor of a thousand that catches length-thinking, and
 * ELITE crosses gallons at the exact 3.785411784 factor with
 * two-decimal answers. Answers are re-derived from the seed on
 * submission like every family; distractors are neighbouring
 * readings in the asked unit.
 */
@Component
public class VolumePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Liters per gallon, the exact US liquid definition. */
    private static final double LITERS_PER_GALLON = 3.785411784;

    /** Offsets for whole-unit distractors. */
    private static final int[] DELTAS = {-1000, -100, -10, -1, 1, 10, 100, 1000};

    /** Offsets in tenths of a cubic meter for the m³ distractor set. */
    private static final int[] TENTH_DELTAS = {-50, -10, -1, 1, 10, 50};

    @Override
    public PuzzleType type() {
        return PuzzleType.VOLUME;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> millilitersToLiters(random);
            case MEDIUM -> litersToMilliliters(random);
            case HARD -> litersToCubicMeters(random);
            case ELITE -> gallonsToLiters(random);
        };
    }

    private PuzzleChallenge millilitersToLiters(Random random) {
        int liters = 1 + random.nextInt(50);
        int milliliters = liters * 1000;
        String answer = liters + "l";
        return new PuzzleChallenge(
                PuzzleType.VOLUME,
                "Milliliters to liters",
                "Convert to liters.",
                List.of(milliliters + "ml", "?"),
                integerOptions(random, answer, liters, "l"),
                answer);
    }

    private PuzzleChallenge litersToMilliliters(Random random) {
        int liters = 1 + random.nextInt(80);
        int milliliters = liters * 1000;
        String answer = milliliters + "ml";
        return new PuzzleChallenge(
                PuzzleType.VOLUME,
                "Liters to milliliters",
                "Convert to milliliters.",
                List.of(liters + "l", "?"),
                integerOptions(random, answer, milliliters, "ml"),
                answer);
    }

    private PuzzleChallenge litersToCubicMeters(Random random) {
        int halfLiters = 1 + random.nextInt(40);
        int liters = halfLiters * 500;
        int tenths = halfLiters * 5;
        String answer = formatTenths(tenths);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = tenths + TENTH_DELTAS[random.nextInt(TENTH_DELTAS.length)];
            return candidate <= 0 ? null : formatTenths(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.VOLUME,
                "Liters to cubic meters",
                "Convert to cubic meters.",
                List.of(liters + "l", "?"),
                options,
                answer);
    }

    private PuzzleChallenge gallonsToLiters(Random random) {
        int gallons = 1 + random.nextInt(40);
        double liters = gallons * LITERS_PER_GALLON;
        String answer = String.format("%.2fl", liters);
        int[] deltas = {-10, -1, 1, 10};
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            double candidate = liters + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : String.format("%.2fl", candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.VOLUME,
                "Gallons to liters",
                "Convert to liters (1 gallon = 3.785411784 liters).",
                List.of(gallons + "gal", "?"),
                options,
                answer);
    }

    private List<String> integerOptions(Random random, String answer, int trueValue, String unit) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : candidate + unit;
        });
    }

    /** Formats tenths of a cubic meter without a trailing ".0". */
    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "m³"
                : (tenths / 10) + "." + (tenths % 10) + "m³";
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
