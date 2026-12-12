package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Rounding puzzles (Phase 61): the nearest honest number.
 *
 * <p>EASY rounds to the nearest ten, MEDIUM to the nearest hundred -
 * the digit in the deciding place is the whole puzzle - HARD rounds
 * a two-decimal number to one place, where the second decimal does
 * the deciding, and ELITE scales up to the nearest thousand. Halves
 * round up, everywhere, and answers are re-derived from the seed on
 * submission like every family; distractors are the neighbouring
 * rounded values a glance at the wrong digit produces.
 */
@Component
public class RoundingPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.ROUNDING;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> roundToPlace(random, 15 + random.nextInt(981), 10);
            case MEDIUM -> roundToPlace(random, 150 + random.nextInt(9801), 100);
            case HARD -> roundToOneDecimal(random);
            case ELITE -> roundToPlace(random, 1500 + random.nextInt(98001), 1000);
        };
    }

    private PuzzleChallenge roundToPlace(Random random, int value, int place) {
        int rounded = ((value + place / 2) / place) * place;
        String answer = Integer.toString(rounded);
        int[] deltas = place == 10
                ? new int[]{-20, -10, -1, 1, 10, 20}
                : place == 100
                        ? new int[]{-200, -100, -10, 10, 100, 200}
                        : new int[]{-10000, -1000, -100, 100, 1000, 10000};
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = rounded + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
        });
        String placeWords = switch (place) {
            case 10 -> "nearest 10";
            case 100 -> "nearest 100";
            default -> "nearest 1,000";
        };
        return new PuzzleChallenge(
                PuzzleType.ROUNDING,
                "Round to the " + placeWords,
                "Round to the " + placeWords + ".",
                List.of(Integer.toString(value), "?"),
                options,
                answer);
    }

    private PuzzleChallenge roundToOneDecimal(Random random) {
        int hundredths = 100 + random.nextInt(9900);
        int tenths = (hundredths + 5) / 10;
        String answer = formatTenths(tenths);
        int[] deltas = {-20, -10, -1, 1, 10, 20};
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = tenths + deltas[random.nextInt(deltas.length)];
            return candidate <= 0 ? null : formatTenths(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.ROUNDING,
                "Round to one decimal place",
                "Round to one decimal place.",
                List.of(String.format("%d.%02d", hundredths / 100, hundredths % 100), "?"),
                options,
                answer);
    }

    private static String formatTenths(int tenths) {
        return (tenths / 10) + "." + (tenths % 10);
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
