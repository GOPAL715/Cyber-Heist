package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

/**
 * Set puzzles (Phase 105): union, intersection, difference and
 * symmetric difference of two finite sets of small integers.
 *
 * <p>The universe grows with difficulty - EASY draws from 1..8 for
 * unions, MEDIUM from 1..12 for intersections, HARD differences
 * from 1..16 and ELITE symmetric differences from 1..20. Sets are
 * drawn element by element and redrawn while either is empty, so
 * every question has two real operands; answers are canonical
 * sorted sets built by exact membership logic and re-derived on
 * submission like every family. Distractors toggle one element of
 * the true result - the classic slip of including or dropping a
 * boundary element.
 */
@Component
public class SetPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    @Override
    public PuzzleType type() {
        return PuzzleType.SETS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int universe;
        String title;
        String question;
        int operation;
        switch (difficulty) {
            case EASY -> {
                universe = 8;
                title = "Union of sets";
                question = "Find A ∪ B.";
                operation = 0;
            }
            case MEDIUM -> {
                universe = 12;
                title = "Intersection of sets";
                question = "Find A ∩ B.";
                operation = 1;
            }
            case HARD -> {
                universe = 16;
                title = "Difference of sets";
                question = "Find A \\ B.";
                operation = 2;
            }
            case ELITE -> {
                universe = 20;
                title = "Symmetric difference";
                question = "Find A △ B.";
                operation = 3;
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        TreeSet<Integer> a;
        TreeSet<Integer> b;
        do {
            a = draw(random, universe);
            b = draw(random, universe);
        } while (a.isEmpty() || b.isEmpty());

        TreeSet<Integer> result = new TreeSet<>();
        for (int element = 1; element <= universe; element++) {
            boolean combined = switch (operation) {
                case 0 -> a.contains(element) || b.contains(element);
                case 1 -> a.contains(element) && b.contains(element);
                case 2 -> a.contains(element) && !b.contains(element);
                default -> a.contains(element) ^ b.contains(element);
            };
            if (combined) {
                result.add(element);
            }
        }

        String answer = format(result);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            TreeSet<Integer> candidate = new TreeSet<>(result);
            int toggled = 1 + random.nextInt(universe);
            if (!candidate.remove(toggled)) {
                candidate.add(toggled);
            }
            return format(candidate);
        });

        return new PuzzleChallenge(
                PuzzleType.SETS,
                title,
                question,
                List.of("A = " + format(a), "B = " + format(b), "?"),
                options,
                answer);
    }

    private static TreeSet<Integer> draw(Random random, int universe) {
        TreeSet<Integer> set = new TreeSet<>();
        for (int element = 1; element <= universe; element++) {
            if (random.nextBoolean()) {
                set.add(element);
            }
        }
        return set;
    }

    /** Canonical dressing: ascending elements, "{}" when empty. */
    static String format(TreeSet<Integer> set) {
        List<String> parts = new ArrayList<>();
        for (int element : set) {
            parts.add(Integer.toString(element));
        }
        return "{" + String.join(", ", parts) + "}";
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
