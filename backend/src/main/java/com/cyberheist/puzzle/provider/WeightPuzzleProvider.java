package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Weight puzzles (Phase 54): grams, kilograms, pounds.
 *
 * <p>EASY scales grams to kilograms and MEDIUM back again - both
 * exact by construction, in thousands. HARD crosses the imperial
 * line to pounds at the exact 0.45359237 factor (two-decimal
 * answers), and ELITE crosses back, where the division is the work.
 * Answers re-derived from the seed on submission like every family;
 * distractors are neighbouring readings in the asked unit.
 */
@Component
public class WeightPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Kilograms per pound, the exact international definition. */
    private static final double KG_PER_LB = 0.45359237;

    /** Offsets a plausible misreading lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.WEIGHT;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> gramsToKilograms(random);
            case MEDIUM -> kilogramsToGrams(random);
            case HARD -> poundsToKilograms(random);
            case ELITE -> kilogramsToPounds(random);
        };
    }

    private PuzzleChallenge gramsToKilograms(Random random) {
        int kilograms = 1 + random.nextInt(50);
        int grams = kilograms * 1000;
        String answer = kilograms + "kg";
        return new PuzzleChallenge(
                PuzzleType.WEIGHT,
                "Grams to kilograms",
                "Convert to kilograms.",
                List.of(grams + "g", "?"),
                integerOptions(random, answer, kilograms, "kg"),
                answer);
    }

    private PuzzleChallenge kilogramsToGrams(Random random) {
        int kilograms = 1 + random.nextInt(80);
        int grams = kilograms * 1000;
        String answer = grams + "g";
        return new PuzzleChallenge(
                PuzzleType.WEIGHT,
                "Kilograms to grams",
                "Convert to grams.",
                List.of(kilograms + "kg", "?"),
                integerOptions(random, answer, grams, "g"),
                answer);
    }

    private PuzzleChallenge poundsToKilograms(Random random) {
        int pounds = 1 + random.nextInt(60);
        double kilograms = pounds * KG_PER_LB;
        String answer = String.format("%.2fkg", kilograms);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            double candidate = kilograms + delta;
            return candidate <= 0 ? null : String.format("%.2fkg", candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.WEIGHT,
                "Pounds to kilograms",
                "Convert to kilograms (1 lb = 0.45359237 kg).",
                List.of(pounds + "lb", "?"),
                options,
                answer);
    }

    private PuzzleChallenge kilogramsToPounds(Random random) {
        int tenths = 20 + random.nextInt(131);
        double kilograms = tenths / 10.0;
        double pounds = kilograms / KG_PER_LB;
        String shown = tenths % 10 == 0
                ? (tenths / 10) + "kg"
                : (tenths / 10) + "." + (tenths % 10) + "kg";
        String answer = String.format("%.2flb", pounds);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            double candidate = pounds + delta;
            return candidate <= 0 ? null : String.format("%.2flb", candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.WEIGHT,
                "Kilograms to pounds",
                "Convert to pounds (1 lb = 0.45359237 kg).",
                List.of(shown, "?"),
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
