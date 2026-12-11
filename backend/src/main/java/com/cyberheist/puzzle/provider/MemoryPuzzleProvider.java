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
 * Memory puzzles (Phase 35): a short symbol sequence is shown, and the
 * player must pick its exact repeat from near-miss candidates.
 *
 * <p>Every symbol is drawn from the seeded generator, so the sequence -
 * and therefore the answer - is re-derived from the seed alone. The
 * distractors are single mutations of the true sequence (one symbol
 * swapped, or two neighbours exchanged): close enough to punish a
 * skimmed glance, never equal to the answer, and mutually distinct by
 * construction through {@link PuzzleGeneratorSupport}.
 *
 * <p>The alphabet deliberately excludes visually ambiguous glyphs
 * ({@code 0/O}, {@code 1/I/L}): a recall test must fail on memory, not
 * on handwriting.
 */
@Component
public class MemoryPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Unambiguous recall alphabet: digits 2-9 and letters A-H. */
    private static final String POOL = "23456789ABCDEFGH";

    @Override
    public PuzzleType type() {
        return PuzzleType.MEMORY;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        int length = lengthFor(difficulty);
        List<String> tokens = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            tokens.add(Character.toString(POOL.charAt(random.nextInt(POOL.length()))));
        }
        String answer = String.join(" ", tokens);

        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            List<String> mutated = new ArrayList<>(tokens);
            if (random.nextBoolean() && mutated.size() >= 2) {
                int i = random.nextInt(mutated.size() - 1);
                if (mutated.get(i).equals(mutated.get(i + 1))) {
                    return null; // swapping equals changes nothing; try another mutation
                }
                String tmp = mutated.get(i);
                mutated.set(i, mutated.get(i + 1));
                mutated.set(i + 1, tmp);
            } else {
                int i = random.nextInt(mutated.size());
                String replacement;
                do {
                    replacement = Character.toString(POOL.charAt(random.nextInt(POOL.length())));
                } while (replacement.equals(mutated.get(i)));
                mutated.set(i, replacement);
            }
            return String.join(" ", mutated);
        });

        return new PuzzleChallenge(
                PuzzleType.MEMORY,
                "Memory recall",
                "Memorise the sequence, then choose its exact repeat.",
                tokens,
                options,
                answer);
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

    private static int lengthFor(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 4;
            case MEDIUM -> 5;
            case HARD -> 7;
            case ELITE -> 9;
        };
    }
}
