package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * A1Z26 puzzles (Phase 68): every letter has a number.
 *
 * <p>EASY and MEDIUM decode a number string back into its word -
 * short entries first, then five-letter ones. HARD runs the cipher
 * the other way, spelling a word out in numbers, and ELITE returns
 * to decoding at six to eight letters, where the string is long
 * enough that guessing the word from its first letters stops
 * working. Words are drawn from the provider's own embedded lists
 * by the seeded generator, and the expected answer is re-derived
 * from the seed on submission like every family; distractors are
 * other entries from the same length band.
 */
@Component
public class A1z26PuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    private static final String[] THREE = {
            "ANT", "BAT", "BEE", "CAT", "DOG", "EEL", "FOX", "HEN", "JAM", "KEY", "MAP", "NET",
            "OAK", "OWL", "PIG", "POD", "RAT", "RIB", "SOW", "VAN", "WEB", "WET", "YAK", "ZOO"
    };
    private static final String[] FOUR = {
            "BEAR", "WOLF", "LION", "DEER", "FROG", "GOAT", "MULE", "LYNX", "PUMA", "MOTH", "WASP", "CRAB",
            "CLAM", "DART", "FERN", "GLEN", "HARP", "JADE", "KELP", "LAVA", "MINT", "PINE", "ROCK", "SAGE",
            "TIDE", "VINE", "WAVE", "ZINC", "ZERO", "ONYX", "LARK", "MARE", "NEST", "OPAL", "QUAY", "ROAM",
            "SILT", "TOAD", "VAST", "WREN"
    };
    private static final String[] FIVE = {
            "EAGLE", "HORSE", "TIGER", "ZEBRA", "OTTER", "MOUSE", "SNAKE", "WHALE", "SHARK", "PANDA", "KOALA",
            "LLAMA", "BISON", "MOOSE", "QUAIL", "HERON", "EGRET", "MAPLE", "CEDAR", "BIRCH", "APPLE", "GRAPE",
            "LEMON", "MELON", "PEACH", "BERRY", "MANGO", "GUAVA", "OLIVE", "BASIL", "CORAL", "FLINT", "ISLET",
            "LEVEL", "CIVIC", "RADAR", "POPPY"
    };
    private static final String[] SIX = {
            "MONKEY", "DONKEY", "RABBIT", "TURTLE", "BEETLE", "SPIDER", "OYSTER", "WALRUS", "HAMSTER",
            "GERBIL", "WEASEL", "MARTEN", "BANANA", "ORANGE", "POTATO", "TOMATO", "PEPPER", "HARBOR"
    };
    private static final String[] SEVEN = {
            "GIRAFFE", "LEOPARD", "CHEETAH", "PENGUIN", "OCTOPUS", "DOLPHIN", "SPARROW", "OSTRICH",
            "BUZZARD", "JAGUAR", "FALCON", "CONDOR"
    };
    private static final String[] EIGHT = {
            "ELEPHANT", "KANGAROO", "PLATYPUS", "ANTELOPE", "FLAMINGO", "STARLING", "HEDGEHOG", "SCORPION"
    };

    @Override
    public PuzzleType type() {
        return PuzzleType.A1Z26;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();

        List<String> pool = poolFor(difficulty);
        String word = pool.get(random.nextInt(pool.size()));
        boolean encode = difficulty == MissionDifficulty.HARD;
        String shown = encode ? word : encode(word);
        String answer = encode ? encode(word) : word;

        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            String candidate = pool.get(random.nextInt(pool.size()));
            if (candidate.equals(word)) {
                return null;
            }
            return encode ? encode(candidate) : candidate;
        });

        String title = encode ? "Spell it in numbers" : "Decode the numbers";
        String question = encode
                ? "Write the word with the A1Z26 cipher (A=1, B=2, ...)."
                : "Decode the A1Z26 numbers into a word (A=1, B=2, ...).";

        return new PuzzleChallenge(
                PuzzleType.A1Z26,
                title,
                question,
                List.of(shown, "?"),
                options,
                answer);
    }

    private static List<String> poolFor(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> concat(THREE, FOUR);
            case MEDIUM -> List.of(FIVE);
            case HARD -> concat(FOUR, FIVE, SIX);
            case ELITE -> concat(SIX, SEVEN, EIGHT);
        };
    }

    private static List<String> concat(String[]... groups) {
        List<String> all = new ArrayList<>();
        for (String[] group : groups) {
            Collections.addAll(all, group);
        }
        return all;
    }

    /** A=1, B=2, ..., Z=26, dash-joined. */
    static String encode(String word) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            if (i > 0) {
                out.append('-');
            }
            out.append(word.charAt(i) - 'A' + 1);
        }
        return out.toString();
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
