package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Quick-calc puzzles: an arithmetic equation with one value hidden.
 *
 * <p>Equations are built from true values first (operands chosen in
 * difficulty ranges, the result computed), then one value slot is replaced
 * by {@code ?} — so every displayed equation is solvable for exactly that
 * value with positive integers, whatever the slot. Families grow with
 * difficulty: addition/subtraction, then multiplication/division with
 * exact quotients, then a bracketed two-step form whose prompt states the
 * order of operations, so nothing depends on guessing a convention.
 * Distractors are the neighbouring integers, via the shared support.
 */
@Component
public class ArithmeticPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.ARITHMETIC;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        Built built = build(random, difficulty);

        int slot = built.valuePositions().get(random.nextInt(built.valuePositions().size()));
        List<String> display = new ArrayList<>(built.tokens());
        long answer = Long.parseLong(display.get(slot));
        display.set(slot, "?");

        List<String> options = PuzzleGeneratorSupport.numericDistractors(random, answer, OPTION_COUNT - 1);
        options.add(Long.toString(answer));
        shuffle(options, random);

        return new PuzzleChallenge(
                PuzzleType.ARITHMETIC,
                "Quick calc",
                built.prompt(),
                display,
                options,
                Long.toString(answer));
    }

    @Override
    public int timeLimitSeconds(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 90;
            case MEDIUM -> 120;
            case HARD -> 150;
            case ELITE -> 180;
        };
    }

    /** One built equation: display tokens (all values shown) plus where the values sit. */
    private record Built(List<String> tokens, List<Integer> valuePositions, String prompt) {
    }

    private static Built build(Random random, MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> random.nextBoolean() ? addition(random, difficulty) : subtraction(random, difficulty);
            case MEDIUM -> switch (random.nextInt(4)) {
                case 0 -> addition(random, difficulty);
                case 1 -> subtraction(random, difficulty);
                case 2 -> multiplication(random, difficulty);
                default -> division(random, difficulty);
            };
            case HARD, ELITE -> switch (random.nextInt(5)) {
                case 0 -> addition(random, difficulty);
                case 1 -> subtraction(random, difficulty);
                case 2 -> multiplication(random, difficulty);
                case 3 -> division(random, difficulty);
                default -> twoStep(random, difficulty);
            };
        };
    }

    /** Inclusive range helper: {@code nextIn(random, min, max)}. */
    private static long nextIn(Random random, long min, long max) {
        return min + random.nextInt((int) (max - min + 1));
    }

    private static Built addition(Random random, MissionDifficulty difficulty) {
        long max = switch (difficulty) {
            case EASY -> 20;
            case MEDIUM -> 90;
            case HARD -> 400;
            case ELITE -> 900;
        };
        long a = nextIn(random, 2, max);
        long b = nextIn(random, 2, max);
        return new Built(
                List.of(Long.toString(a), "+", Long.toString(b), "=", Long.toString(a + b)),
                List.of(0, 2, 4),
                "Solve for ?. The missing number makes the sum correct.");
    }

    private static Built subtraction(Random random, MissionDifficulty difficulty) {
        long max = switch (difficulty) {
            case EASY -> 20;
            case MEDIUM -> 90;
            case HARD -> 400;
            case ELITE -> 900;
        };
        long result = nextIn(random, 2, max);
        long b = nextIn(random, 1, max);
        long a = result + b;
        return new Built(
                List.of(Long.toString(a), "-", Long.toString(b), "=", Long.toString(result)),
                List.of(0, 2, 4),
                "Solve for ?. The missing number makes the difference correct.");
    }

    private static Built multiplication(Random random, MissionDifficulty difficulty) {
        long aMax = switch (difficulty) {
            case EASY -> 9;
            case MEDIUM -> 15;
            case HARD -> 29;
            case ELITE -> 99;
        };
        long bMax = switch (difficulty) {
            case EASY -> 9;
            case MEDIUM -> 12;
            case HARD -> 19;
            case ELITE -> 49;
        };
        long aMin = difficulty == MissionDifficulty.ELITE ? 21 : 2;
        long a = nextIn(random, aMin, aMax);
        long b = nextIn(random, 2, bMax);
        return new Built(
                List.of(Long.toString(a), "×", Long.toString(b), "=", Long.toString(a * b)),
                List.of(0, 2, 4),
                "Solve for ?. The missing number makes the product correct.");
    }

    private static Built division(Random random, MissionDifficulty difficulty) {
        long dMax = switch (difficulty) {
            case EASY -> 9;
            case MEDIUM -> 12;
            case HARD -> 19;
            case ELITE -> 29;
        };
        long qMax = switch (difficulty) {
            case EASY -> 9;
            case MEDIUM -> 15;
            case HARD -> 25;
            case ELITE -> 49;
        };
        long divisor = nextIn(random, 2, dMax);
        long quotient = nextIn(random, 2, qMax);
        long dividend = divisor * quotient;
        return new Built(
                List.of(Long.toString(dividend), "÷", Long.toString(divisor), "=", Long.toString(quotient)),
                List.of(0, 2, 4),
                "Solve for ?. The missing number makes the quotient correct.");
    }

    /** {@code (a + b) × c} with the brackets displayed, so order is never ambiguous. */
    private static Built twoStep(Random random, MissionDifficulty difficulty) {
        long abMax = difficulty == MissionDifficulty.ELITE ? 250 : 40;
        long cMax = difficulty == MissionDifficulty.ELITE ? 19 : 9;
        long a = nextIn(random, 3, abMax);
        long b = nextIn(random, 3, abMax);
        long c = nextIn(random, 2, cMax);
        long result = (a + b) * c;
        return new Built(
                List.of("(", Long.toString(a), "+", Long.toString(b), ")", "×",
                        Long.toString(c), "=", Long.toString(result)),
                List.of(1, 3, 6, 8),
                "Work out the brackets first, then multiply. Solve for ?.");
    }

    private static void shuffle(List<String> values, Random random) {
        for (int i = values.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            String tmp = values.get(i);
            values.set(i, values.get(j));
            values.set(j, tmp);
        }
    }
}
