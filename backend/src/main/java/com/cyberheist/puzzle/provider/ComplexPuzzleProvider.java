package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Complex number puzzles (Phase 99): add, subtract and multiply in
 * the complex plane.
 *
 * <p>EASY adds with single-digit components, MEDIUM subtracts with
 * components to twelve, and HARD/ELITE multiply - where the
 * imaginary cross-terms and the sign of i-squared are exactly what
 * a hurried player gets wrong. Operands and answers share one
 * canonical dressing ({@code (a + bi)}, a bare real when the
 * imaginary part vanishes, a bare imaginary when the real does),
 * built by exact integer arithmetic and re-derived on submission
 * like every family; distractors perturb one component at a time,
 * the classic slip. Zero operands are redrawn.
 */
@Component
public class ComplexPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Component nudges a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -5, -2, -1, 1, 2, 5, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.COMPLEX;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int maxComponent;
        String title;
        String question;
        int operation;
        switch (difficulty) {
            case EASY -> {
                maxComponent = 9;
                title = "Add complex numbers";
                question = "Add the complex numbers.";
                operation = 0;
            }
            case MEDIUM -> {
                maxComponent = 12;
                title = "Subtract complex numbers";
                question = "Subtract the complex numbers.";
                operation = 1;
            }
            case HARD -> {
                maxComponent = 9;
                title = "Multiply complex numbers";
                question = "Multiply the complex numbers.";
                operation = 2;
            }
            case ELITE -> {
                maxComponent = 15;
                title = "Multiply complex numbers";
                question = "Multiply the complex numbers.";
                operation = 2;
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        int a;
        int b;
        int c;
        int d;
        do {
            a = random.nextInt(2 * maxComponent + 1) - maxComponent;
            b = random.nextInt(2 * maxComponent + 1) - maxComponent;
            c = random.nextInt(2 * maxComponent + 1) - maxComponent;
            d = random.nextInt(2 * maxComponent + 1) - maxComponent;
        } while ((a == 0 && b == 0) || (c == 0 && d == 0));

        int real;
        int imaginary;
        switch (operation) {
            case 0 -> {
                real = a + c;
                imaginary = b + d;
            }
            case 1 -> {
                real = a - c;
                imaginary = b - d;
            }
            default -> {
                real = a * c - b * d;
                imaginary = a * d + b * c;
            }
        }

        String answer = format(real, imaginary);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidateReal = real;
            int candidateImaginary = imaginary;
            if (random.nextBoolean()) {
                candidateReal += DELTAS[random.nextInt(DELTAS.length)];
            } else {
                candidateImaginary += DELTAS[random.nextInt(DELTAS.length)];
            }
            if (candidateReal == real && candidateImaginary == imaginary) {
                return null;
            }
            return format(candidateReal, candidateImaginary);
        });

        return new PuzzleChallenge(
                PuzzleType.COMPLEX,
                title,
                question,
                List.of(format(a, b), format(c, d), "?"),
                options,
                answer);
    }

    /** Canonical dressing: bare real, bare imaginary, or "a + bi" with the sign carried by the operator. */
    static String format(int real, int imaginary) {
        if (imaginary == 0) {
            return "(" + real + ")";
        }
        if (real == 0) {
            return "(" + imaginary + "i)";
        }
        return imaginary > 0
                ? "(" + real + " + " + imaginary + "i)"
                : "(" + real + " - " + (-imaginary) + "i)";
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
