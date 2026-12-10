package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Anagram puzzles: letters of a word, shuffled deterministically.
 *
 * <p>The word is drawn from a themed bank keyed by difficulty length, the
 * shuffle is seeded Fisher-Yates (never the identity), and distractors are
 * other bank words of the same length whose letter multiset differs from
 * the answer's — so exactly one option can be spelled from the displayed
 * letters, and a player is never failed for finding a second valid word
 * the options also accept. The answer is re-derived from the seed (bank
 * pick + shuffle) exactly like every other provider.
 */
@Component
public class AnagramPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Banked by word length; curated so no two same-length words share a letter multiset. */
    private static final List<String> FOUR = List.of(
            "VOID", "HACK", "NODE", "DATA", "BYTE", "CODE", "GATE", "LOOP", "PING", "ROOT");
    private static final List<String> FIVE = List.of(
            "CYBER", "GHOST", "MODEM", "PIXEL", "VIRUS", "PROXY", "TOKEN");
    private static final List<String> SIX = List.of(
            "CIPHER", "SIGNAL", "VECTOR", "NEURAL", "SYNTAX", "TROJAN", "KERNEL");
    private static final List<String> SEVEN = List.of(
            "PHANTOM", "QUANTUM", "NETWORK", "SPECTRE", "MALWARE");
    private static final List<String> EIGHT = List.of(
            "FIREWALL", "OVERRIDE", "BACKDOOR", "PROTOCOL", "INTRUDER");

    @Override
    public PuzzleType type() {
        return PuzzleType.ANAGRAM;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        List<String> bank = bankFor(difficulty, random);
        String answer = bank.get(random.nextInt(bank.size()));
        String scrambled = scramble(answer, random);

        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            String candidate = bank.get(random.nextInt(bank.size()));
            // A distractor that is itself an anagram of the answer would be a
            // second defensible answer; the supported contract forbids it.
            return sortedLetters(candidate).equals(sortedLetters(answer)) ? null : candidate;
        });

        return new PuzzleChallenge(
                PuzzleType.ANAGRAM,
                "Unscramble the word",
                "The letters are shuffled. Choose the word they form.",
                List.of(spaced(scrambled)),
                options,
                answer);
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

    private static List<String> bankFor(MissionDifficulty difficulty, Random random) {
        return switch (difficulty) {
            case EASY -> random.nextBoolean() ? FOUR : FIVE;
            case MEDIUM -> SIX;
            case HARD -> SEVEN;
            case ELITE -> EIGHT;
        };
    }

    /** Seeded Fisher-Yates; retries deterministically until the shuffle differs from the word. */
    private static String scramble(String word, Random random) {
        char[] letters = word.toCharArray();
        String scrambled;
        do {
            for (int i = letters.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                char tmp = letters[i];
                letters[i] = letters[j];
                letters[j] = tmp;
            }
            scrambled = new String(letters);
        } while (scrambled.equals(word));
        return scrambled;
    }

    private static String spaced(String scrambled) {
        StringBuilder display = new StringBuilder(scrambled.length() * 2);
        for (int i = 0; i < scrambled.length(); i++) {
            if (i > 0) {
                display.append(' ');
            }
            display.append(scrambled.charAt(i));
        }
        return display.toString();
    }

    private static String sortedLetters(String word) {
        char[] letters = word.toCharArray();
        Arrays.sort(letters);
        return new String(letters);
    }

    /** Visible for tests asserting distractor pools never run dry. */
    static List<String> bankWords() {
        List<String> all = new ArrayList<>();
        all.addAll(FOUR);
        all.addAll(FIVE);
        all.addAll(SIX);
        all.addAll(SEVEN);
        all.addAll(EIGHT);
        return List.copyOf(all);
    }
}
