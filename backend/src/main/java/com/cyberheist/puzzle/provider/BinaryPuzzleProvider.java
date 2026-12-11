package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Binary conversion puzzles (Phase 38): decimal to fixed-width binary at
 * EASY/MEDIUM/ELITE, binary back to decimal at HARD.
 *
 * <p>Everything is drawn from the seeded generator, so the challenge and
 * its single correct option re-derive identically at submission time.
 * Distractors are one-bit flips (binary side) or small numeric offsets
 * (decimal side) - near enough to punish a place-value slip, never the
 * answer itself. Widths are fixed per difficulty and always rendered,
 * so "0110" and "110" are different options by design, not by accident.
 */
@Component
public class BinaryPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.BINARY;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> decimalToBinary(random, 3, 15, 4);
            case MEDIUM -> decimalToBinary(random, 16, 63, 6);
            case HARD -> binaryToDecimal(random);
            case ELITE -> decimalToBinary(random, 64, 255, 8);
        };
    }

    private PuzzleChallenge decimalToBinary(Random random, int min, int max, int width) {
        int value = min + random.nextInt(max - min + 1);
        String answer = binary(value, width);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            char[] bits = answer.toCharArray();
            int i = random.nextInt(bits.length);
            bits[i] = bits[i] == '0' ? '1' : '0';
            return new String(bits);
        });
        return new PuzzleChallenge(
                PuzzleType.BINARY,
                "Base conversion",
                "Convert the decimal number to binary.",
                List.of(Integer.toString(value)),
                options,
                answer);
    }

    private PuzzleChallenge binaryToDecimal(Random random) {
        int width = 6 + random.nextInt(3); // 6..8 bits
        int min = 1 << (width - 1);        // leading bit set: full-width reading
        int value = min + random.nextInt(min); // [2^(w-1), 2^w)
        String binary = binary(value, width);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(
                random, Integer.toString(value), OPTION_COUNT, guard -> {
                    int offset = switch (random.nextInt(6)) {
                        case 0 -> -4;
                        case 1 -> -2;
                        case 2 -> -1;
                        case 3 -> 1;
                        case 4 -> 2;
                        default -> 4;
                    };
                    int candidate = value + offset;
                    return candidate < 0 ? null : Integer.toString(candidate);
                });
        return new PuzzleChallenge(
                PuzzleType.BINARY,
                "Base conversion",
                "Convert the binary number to decimal.",
                List.of(binary),
                options,
                Integer.toString(value));
    }

    private static String binary(int value, int width) {
        String bits = Integer.toBinaryString(value);
        return "0".repeat(Math.max(0, width - bits.length())) + bits;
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
