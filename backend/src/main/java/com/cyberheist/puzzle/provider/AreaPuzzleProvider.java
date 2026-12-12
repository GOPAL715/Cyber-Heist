package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Area puzzles (Phase 58): squared units, squared traps.
 *
 * <p>EASY scales square meters to square centimeters and MEDIUM
 * back again - a factor of ten thousand, where the length family's
 * hundred is the usual wrong answer. HARD runs square kilometers
 * (one decimal) down to square meters at a factor of a million, and
 * ELITE converts hectares, the surveyor's unit nobody remembers.
 * Answers are exact integers re-derived from the seed on submission
 * like every family; distractors are neighbouring readings in the
 * asked unit.
 */
@Component
public class AreaPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible misreading lands on. */
    private static final int[] DELTAS = {-10000, -100, -10, -1, 1, 10, 100, 10000};

    @Override
    public PuzzleType type() {
        return PuzzleType.AREA;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> metersToCentimeters(random);
            case MEDIUM -> centimetersToMeters(random);
            case HARD -> kilometersToMeters(random);
            case ELITE -> hectaresToMeters(random);
        };
    }

    private PuzzleChallenge metersToCentimeters(Random random) {
        int squareMeters = 1 + random.nextInt(20);
        long squareCentimeters = squareMeters * 10000L;
        String answer = squareCentimeters + "cm²";
        return new PuzzleChallenge(
                PuzzleType.AREA,
                "Square meters to square centimeters",
                "Convert to square centimeters.",
                List.of(squareMeters + "m²", "?"),
                integerOptions(random, answer, squareCentimeters, "cm²"),
                answer);
    }

    private PuzzleChallenge centimetersToMeters(Random random) {
        int squareMeters = 1 + random.nextInt(50);
        long squareCentimeters = squareMeters * 10000L;
        String answer = squareMeters + "m²";
        return new PuzzleChallenge(
                PuzzleType.AREA,
                "Square centimeters to square meters",
                "Convert to square meters.",
                List.of(squareCentimeters + "cm²", "?"),
                integerOptions(random, answer, squareMeters, "m²"),
                answer);
    }

    private PuzzleChallenge kilometersToMeters(Random random) {
        int tenths = 5 + random.nextInt(86);
        long squareMeters = tenths * 100000L;
        String answer = squareMeters + "m²";
        return new PuzzleChallenge(
                PuzzleType.AREA,
                "Square kilometers to square meters",
                "Convert to square meters.",
                List.of(formatTenths(tenths), "?"),
                integerOptions(random, answer, squareMeters, "m²"),
                answer);
    }

    private PuzzleChallenge hectaresToMeters(Random random) {
        int hectares = 1 + random.nextInt(40);
        long squareMeters = hectares * 10000L;
        String answer = squareMeters + "m²";
        return new PuzzleChallenge(
                PuzzleType.AREA,
                "Hectares to square meters",
                "Convert to square meters.",
                List.of(hectares + "ha", "?"),
                integerOptions(random, answer, squareMeters, "m²"),
                answer);
    }

    private List<String> integerOptions(Random random, String answer, long trueValue, String unit) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : candidate + unit;
        });
    }

    /** Formats tenths of km² without a trailing ".0". */
    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "km²"
                : (tenths / 10) + "." + (tenths % 10) + "km²";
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
