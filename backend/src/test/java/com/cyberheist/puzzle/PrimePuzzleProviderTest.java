package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.PrimePuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrimePuzzleProviderTest {

    private final PrimePuzzleProvider provider = new PrimePuzzleProvider();

    /** The test's own trial division, independent of the provider's. */
    private static boolean isPrime(int value) {
        if (value < 2) {
            return false;
        }
        for (int divisor = 2; divisor * divisor <= value; divisor++) {
            if (value % divisor == 0) {
                return false;
            }
        }
        return true;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 5150L))
                    .isEqualTo(provider.create(difficulty, 5150L));
        }
    }

    @Test
    @DisplayName("neighbour modes name the true next/previous prime; spot modes hide exactly one prime")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());

                List<String> tokens = challenge.sequence();
                switch (difficulty) {
                    case EASY -> {
                        assertThat(tokens).as(where).hasSize(2);
                        assertThat(tokens.get(1)).as(where).isEqualTo("?");
                        int shown = Integer.parseInt(tokens.get(0));
                        int expected = shown + 1;
                        while (!isPrime(expected)) {
                            expected++;
                        }
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isEqualTo(expected);
                    }
                    case MEDIUM -> {
                        assertThat(tokens).as(where).hasSize(2);
                        assertThat(tokens.get(1)).as(where).isEqualTo("?");
                        int shown = Integer.parseInt(tokens.get(0));
                        int expected = shown - 1;
                        while (!isPrime(expected)) {
                            expected--;
                        }
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isEqualTo(expected);
                    }
                    case HARD, ELITE -> {
                        assertThat(tokens).as(where).hasSize(4);
                        List<Integer> primes = tokens.stream()
                                .map(Integer::parseInt)
                                .filter(PrimePuzzleProviderTest::isPrime)
                                .toList();
                        assertThat(primes).as(where + " must show exactly one prime").hasSize(1);
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isEqualTo(primes.get(0));
                        assertThat(new HashSet<>(challenge.options()))
                                .as(where + " options must be the shown numbers")
                                .containsExactlyInAnyOrderElementsOf(tokens);
                    }
                }
            }
        }
    }
}
