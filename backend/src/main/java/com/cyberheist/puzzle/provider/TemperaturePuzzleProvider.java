package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Temperature puzzles (Phase 52): the three scales, honestly converted.
 *
 * <p>EASY runs Celsius to Fahrenheit, MEDIUM back again - the
 * multiply-by-nine-fifths is where the slips live - HARD drops from
 * Kelvin to Celsius, and ELITE chains Fahrenheit through Celsius to
 * Kelvin in one conversion. Draws are chosen so every answer is
 * exact: Celsius inputs are multiples of five (whole Fahrenheit) or
 * whole degrees (Kelvin's 273.15 lands on two decimals). Answers are
 * re-derived from the seed on submission like every family;
 * distractors are neighbouring readings in the answer's own scale.
 */
@Component
public class TemperaturePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible misreading lands on, in the answer's units. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.TEMPERATURE;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> celsiusToFahrenheit(random);
            case MEDIUM -> fahrenheitToCelsius(random);
            case HARD -> kelvinToCelsius(random);
            case ELITE -> fahrenheitToKelvin(random);
        };
    }

    private PuzzleChallenge celsiusToFahrenheit(Random random) {
        int celsius = 5 * (random.nextInt(11) - 2);
        int fahrenheit = celsius * 9 / 5 + 32;
        String answer = fahrenheit + "°F";
        return new PuzzleChallenge(
                PuzzleType.TEMPERATURE,
                "Celsius to Fahrenheit",
                "Convert to Fahrenheit.",
                List.of(celsius + "°C", "?"),
                integerOptions(random, answer, fahrenheit, "°F"),
                answer);
    }

    private PuzzleChallenge fahrenheitToCelsius(Random random) {
        int celsius = 5 * (random.nextInt(11) - 2);
        int fahrenheit = celsius * 9 / 5 + 32;
        String answer = celsius + "°C";
        return new PuzzleChallenge(
                PuzzleType.TEMPERATURE,
                "Fahrenheit to Celsius",
                "Convert to Celsius.",
                List.of(fahrenheit + "°F", "?"),
                integerOptions(random, answer, celsius, "°C"),
                answer);
    }

    private PuzzleChallenge kelvinToCelsius(Random random) {
        int celsius = -20 + random.nextInt(81);
        double kelvin = celsius + 273.15;
        String answer = celsius + "°C";
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = celsius + DELTAS[random.nextInt(DELTAS.length)];
            return candidate + "°C";
        });
        return new PuzzleChallenge(
                PuzzleType.TEMPERATURE,
                "Kelvin to Celsius",
                "Convert to Celsius.",
                List.of(formatKelvin(kelvin), "?"),
                options,
                answer);
    }

    private PuzzleChallenge fahrenheitToKelvin(Random random) {
        int celsius = 5 * (random.nextInt(11) - 2);
        int fahrenheit = celsius * 9 / 5 + 32;
        double kelvin = celsius + 273.15;
        String answer = formatKelvin(kelvin);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            return formatKelvin(kelvin + delta);
        });
        return new PuzzleChallenge(
                PuzzleType.TEMPERATURE,
                "Fahrenheit to Kelvin",
                "Convert to Kelvin.",
                List.of(fahrenheit + "°F", "?"),
                options,
                answer);
    }

    private List<String> integerOptions(Random random, String answer, int trueValue, String unit) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate + unit;
        });
    }

    private static String formatKelvin(double kelvin) {
        return String.format("%.2fK", kelvin);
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
