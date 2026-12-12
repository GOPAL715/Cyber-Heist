package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Speed puzzles (Phase 56): kilometers, miles, and meters per second.
 *
 * <p>EASY converts km/h down to m/s and MEDIUM back up - the 3.6
 * factor is the whole lesson, and the draws keep it exact to a tenth.
 * HARD crosses to miles per hour at the exact 1.609344 factor, and
 * ELITE crosses back, where the division produces the two-decimal
 * answers. Every answer is re-derived from the seed on submission
 * like every family; distractors are neighbouring readings in the
 * asked unit.
 */
@Component
public class SpeedPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Kilometers per hour per mile per hour, the exact international definition. */
    private static final double KMH_PER_MPH = 1.609344;

    /** Offsets for whole-unit distractors. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    /** Offsets in tenths of km/h for the km/h distractor set. */
    private static final int[] TENTH_DELTAS = {-360, -36, -10, -1, 1, 10, 36, 360};

    @Override
    public PuzzleType type() {
        return PuzzleType.SPEED;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> kilometersPerHourToMetersPerSecond(random);
            case MEDIUM -> metersPerSecondToKilometersPerHour(random);
            case HARD -> milesPerHourToKilometersPerHour(random);
            case ELITE -> kilometersPerHourToMilesPerHour(random);
        };
    }

    private PuzzleChallenge kilometersPerHourToMetersPerSecond(Random random) {
        int metersPerSecond = 3 + random.nextInt(43);
        int tenths = metersPerSecond * 36;
        String answer = metersPerSecond + "m/s";
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = metersPerSecond + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : candidate + "m/s";
        });
        return new PuzzleChallenge(
                PuzzleType.SPEED,
                "Kilometers per hour to meters per second",
                "Convert to meters per second.",
                List.of(formatTenths(tenths), "?"),
                options,
                answer);
    }

    private PuzzleChallenge metersPerSecondToKilometersPerHour(Random random) {
        int metersPerSecond = 3 + random.nextInt(43);
        int tenths = metersPerSecond * 36;
        String answer = formatTenths(tenths);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = tenths + TENTH_DELTAS[random.nextInt(TENTH_DELTAS.length)];
            return candidate <= 0 ? null : formatTenths(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.SPEED,
                "Meters per second to kilometers per hour",
                "Convert to kilometers per hour.",
                List.of(metersPerSecond + "m/s", "?"),
                options,
                answer);
    }

    private PuzzleChallenge milesPerHourToKilometersPerHour(Random random) {
        int mph = 5 + random.nextInt(116);
        double kmh = mph * KMH_PER_MPH;
        String answer = String.format("%.2fkm/h", kmh);
        List<String> options = decimalOptions(random, answer, kmh, "km/h");
        return new PuzzleChallenge(
                PuzzleType.SPEED,
                "Miles per hour to kilometers per hour",
                "Convert to kilometers per hour (1 mph = 1.609344 km/h).",
                List.of(mph + "mph", "?"),
                options,
                answer);
    }

    private PuzzleChallenge kilometersPerHourToMilesPerHour(Random random) {
        int kmh = 10 + random.nextInt(171);
        double mph = kmh / KMH_PER_MPH;
        String answer = String.format("%.2fmph", mph);
        List<String> options = decimalOptions(random, answer, mph, "mph");
        return new PuzzleChallenge(
                PuzzleType.SPEED,
                "Kilometers per hour to miles per hour",
                "Convert to miles per hour (1 mph = 1.609344 km/h).",
                List.of(kmh + "km/h", "?"),
                options,
                answer);
    }

    private List<String> decimalOptions(Random random, String answer, double trueValue, String unit) {
        int[] deltas = {-10, -1, 1, 10};
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            double candidate = trueValue + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : String.format("%.2f%s", candidate, unit);
        });
    }

    /** Formats tenths of km/h without a trailing ".0". */
    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "km/h"
                : (tenths / 10) + "." + (tenths % 10) + "km/h";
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
