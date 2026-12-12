package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Length puzzles (Phase 53): metres, centimetres, kilometers, inches.
 *
 * <p>EASY scales meters to centimeters, MEDIUM back again, HARD runs
 * kilometers (one decimal) down to meters, and ELITE crosses to
 * inches at the exact 2.54 factor - the one conversion here that
 * cannot be done by moving a decimal point. Draws keep every answer
 * exact (whole units, or two decimals for inches) and re-derived
 * from the seed on submission like every family; distractors are
 * neighbouring readings in the answer's own unit.
 */
@Component
public class LengthPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible misreading lands on. */
    private static final int[] DELTAS = {-100, -10, -2, -1, 1, 2, 10, 100};

    @Override
    public PuzzleType type() {
        return PuzzleType.LENGTH;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> metersToCentimeters(random);
            case MEDIUM -> centimetersToMeters(random);
            case HARD -> kilometersToMeters(random);
            case ELITE -> inchesToCentimeters(random);
        };
    }

    private PuzzleChallenge metersToCentimeters(Random random) {
        int meters = 1 + random.nextInt(50);
        int centimeters = meters * 100;
        String answer = centimeters + "cm";
        return new PuzzleChallenge(
                PuzzleType.LENGTH,
                "Meters to centimeters",
                "Convert to centimeters.",
                List.of(meters + "m", "?"),
                integerOptions(random, answer, centimeters, "cm"),
                answer);
    }

    private PuzzleChallenge centimetersToMeters(Random random) {
        int meters = 1 + random.nextInt(50);
        int centimeters = meters * 100;
        String answer = meters + "m";
        return new PuzzleChallenge(
                PuzzleType.LENGTH,
                "Centimeters to meters",
                "Convert to meters.",
                List.of(centimeters + "cm", "?"),
                integerOptions(random, answer, meters, "m"),
                answer);
    }

    private PuzzleChallenge kilometersToMeters(Random random) {
        int tenths = 5 + random.nextInt(86);
        int meters = tenths * 100;
        String answer = meters + "m";
        return new PuzzleChallenge(
                PuzzleType.LENGTH,
                "Kilometers to meters",
                "Convert to meters.",
                List.of(String.format("%.1fkm", tenths / 10.0), "?"),
                integerOptions(random, answer, meters, "m"),
                answer);
    }

    private PuzzleChallenge inchesToCentimeters(Random random) {
        int inches = 1 + random.nextInt(60);
        double centimeters = inches * 2.54;
        String answer = String.format("%.2fcm", centimeters);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            double candidate = centimeters + delta;
            return candidate <= 0 ? null : String.format("%.2fcm", candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.LENGTH,
                "Inches to centimeters",
                "Convert to centimeters (1 inch = 2.54 cm).",
                List.of(inches + "in", "?"),
                options,
                answer);
    }

    private List<String> integerOptions(Random random, String answer, int trueValue, String unit) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : candidate + unit;
        });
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
