package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Roman numeral puzzles (Phase 44): a number in one system, its twin in
 * the other. EASY and MEDIUM ask
 * decimal to Roman; HARD and ELITE run the conversion backwards, which
 * is where the subtractive pairs (IV, XL, CM) start doing real damage.
 *
 * <p>The numeral is built by the textbook greedy algorithm from the
 * seeded value, and the same function derives the expected answer on
 * submission, so the conversion a player is shown is always the
 * conversion they are graded against. Distractors are the neighbouring
 * values rendered in the answer's system - a misread pair lands on one
 * of them.
 */
@Component
public class RomanPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    private static final int[] AMOUNTS = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    /** Inclusive value range and direction per difficulty. */
    private record Shape(int min, int max, boolean romanToDecimal) {
    }

    @Override
    public PuzzleType type() {
        return PuzzleType.ROMAN;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        Shape shape = shapeFor(difficulty);
        int value = shape.min() + random.nextInt(shape.max() - shape.min() + 1);

        String answer;
        List<String> options;
        if (shape.romanToDecimal()) {
            answer = Integer.toString(value);
            final int trueValue = value;
            options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
                int delta = random.nextInt(21) - 10;
                if (delta == 0) {
                    return null;
                }
                int candidate = trueValue + delta;
                return candidate <= 0 ? null : Integer.toString(candidate);
            });
        } else {
            answer = toRoman(value);
            final int trueValue = value;
            options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
                int delta = random.nextInt(21) - 10;
                if (delta == 0) {
                    return null;
                }
                int candidate = trueValue + delta;
                return candidate < 1 ? null : toRoman(candidate);
            });
        }

        String shown = shape.romanToDecimal() ? toRoman(value) : Integer.toString(value);
        return new PuzzleChallenge(
                PuzzleType.ROMAN,
                "Roman numerals",
                shape.romanToDecimal()
                        ? "What number is this in decimal?"
                        : "How is this number written in Roman numerals?",
                List.of(shown, "?"),
                options,
                answer);
    }

    /** Decimal to Roman with subtractive pairs; the provider's one conversion, used both ways. */
    static String toRoman(int value) {
        StringBuilder out = new StringBuilder();
        int remaining = value;
        for (int i = 0; i < AMOUNTS.length; i++) {
            while (remaining >= AMOUNTS[i]) {
                out.append(SYMBOLS[i]);
                remaining -= AMOUNTS[i];
            }
        }
        return out.toString();
    }

    private static Shape shapeFor(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new Shape(4, 39, false);
            case MEDIUM -> new Shape(10, 99, false);
            case HARD -> new Shape(40, 199, true);
            case ELITE -> new Shape(100, 399, true);
        };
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
