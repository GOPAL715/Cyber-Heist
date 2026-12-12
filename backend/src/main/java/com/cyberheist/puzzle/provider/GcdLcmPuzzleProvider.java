package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * GCD/LCM puzzles (Phase 51): shared divisors, shared multiples.
 *
 * <p>EASY finds the greatest common divisor of a pair built from a
 * hidden common factor, MEDIUM the least common multiple of a pair,
 * HARD the divisor of a triple, and ELITE the multiple of a larger
 * pair whose answer stays three-digit. The target value is drawn
 * first and the shown numbers built around it, so the answer is
 * exact by construction and re-derived from the seed on submission
 * like every family. Distractors are neighbouring integers - the
 * almost-shared divisor and the almost-common multiple.
 */
@Component
public class GcdLcmPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -5, -2, -1, 1, 2, 5, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.GCDLCM;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> gcdOf(random, 2);
            case MEDIUM -> lcmOf(random, 15, Integer.MAX_VALUE);
            case HARD -> gcdOf(random, 3);
            case ELITE -> lcmOf(random, 30, 240);
        };
    }

    /** gcd of {@code count} numbers built as multiples of a drawn common factor. */
    private PuzzleChallenge gcdOf(Random random, int count) {
        int factor = 2 + random.nextInt(count == 2 ? 11 : 10);
        int[] parts = new int[count];
        int combined = 0;
        do {
            combined = 0;
            for (int i = 0; i < count; i++) {
                int multiplier = 2 + random.nextInt(8);
                parts[i] = multiplier;
                combined = gcd(combined, multiplier);
            }
        } while (combined != 1);
        int[] numbers = new int[count];
        for (int i = 0; i < count; i++) {
            numbers[i] = parts[i] * factor;
        }
        String answer = Integer.toString(factor);
        return challenge(random, "gcd", numbers, answer, "What is the greatest common divisor?");
    }

    /** lcm of a pair; ELITE draws from a wider range but caps the answer at three digits. */
    private PuzzleChallenge lcmOf(Random random, int maxInput, int maxAnswer) {
        int[] numbers = new int[2];
        int answer;
        do {
            numbers[0] = 3 + random.nextInt(maxInput - 2);
            numbers[1] = 3 + random.nextInt(maxInput - 2);
            answer = lcm(numbers[0], numbers[1]);
        } while (answer > maxAnswer);
        return challenge(random, "lcm", numbers, Integer.toString(answer), "What is the least common multiple?");
    }

    private static int lcm(int a, int b) {
        return a / gcd(a, b) * b;
    }

    private PuzzleChallenge challenge(Random random, String function, int[] numbers, String answer, String question) {
        StringBuilder shown = new StringBuilder(function).append('(');
        for (int i = 0; i < numbers.length; i++) {
            if (i > 0) {
                shown.append(", ");
            }
            shown.append(numbers[i]);
        }
        shown.append(')');
        List<String> options = numericOptions(random, answer, Integer.parseInt(answer));
        String title = function.equals("gcd") ? "Greatest common divisor" : "Least common multiple";
        return new PuzzleChallenge(
                PuzzleType.GCDLCM,
                title,
                question,
                List.of(shown.toString(), "?"),
                options,
                answer);
    }

    private List<String> numericOptions(Random random, String answer, int trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : Integer.toString(candidate);
        });
    }

    static int gcd(int a, int b) {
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
