package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Hex puzzles (Phase 80): base sixteen, both directions.
 *
 * <p>EASY reads a one- and two-digit hex byte into decimal, MEDIUM
 * writes decimal back as hex - the A-F letters are where the slips
 * live - HARD adds two hex numbers and answers in decimal, and
 * ELITE reads three-digit hex values back. Every value is drawn in
 * decimal first and rendered in hex by the same conversion the
 * answer is graded against on submission, like every family;
 * distractors are neighbouring integers in the answer's own base.
 */
@Component
public class HexPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for decimal distractors. */
    private static final int[] DELTAS = {-100, -10, -2, -1, 1, 2, 10, 100};

    @Override
    public PuzzleType type() {
        return PuzzleType.HEX;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> hexToDecimal(random, 16 + random.nextInt(240));
            case MEDIUM -> decimalToHex(random, 16 + random.nextInt(240));
            case HARD -> hexAddition(random);
            case ELITE -> hexToDecimal(random, 256 + random.nextInt(3841));
        };
    }

    private PuzzleChallenge hexToDecimal(Random random, int decimal) {
        String answer = Integer.toString(decimal);
        return new PuzzleChallenge(
                PuzzleType.HEX,
                "Hex to decimal",
                "Convert to decimal.",
                List.of(hex(decimal), "?"),
                numericOptions(random, answer, decimal),
                answer);
    }

    private PuzzleChallenge decimalToHex(Random random, int decimal) {
        String answer = hex(decimal);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = decimal + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : hex(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.HEX,
                "Decimal to hex",
                "Convert to hexadecimal.",
                List.of(Integer.toString(decimal), "?"),
                options,
                answer);
    }

    private PuzzleChallenge hexAddition(Random random) {
        int first = 16 + random.nextInt(185);
        int second = 16 + random.nextInt(185);
        int sum = first + second;
        String answer = Integer.toString(sum);
        return new PuzzleChallenge(
                PuzzleType.HEX,
                "Hex addition",
                "Add the hexadecimal numbers. Give the answer in decimal.",
                List.of(hex(first) + " + " + hex(second), "?"),
                numericOptions(random, answer, sum),
                answer);
    }

    private List<String> numericOptions(Random random, String answer, int trueValue) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
    }

    private static String hex(int decimal) {
        return "0x" + Integer.toHexString(decimal).toUpperCase();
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
