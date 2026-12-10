package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.AnagramPuzzleProvider;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnagramPuzzleProviderTest {

    private final AnagramPuzzleProvider provider = new AnagramPuzzleProvider();

    private static String sorted(String value) {
        char[] chars = value.toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 4242L))
                    .isEqualTo(provider.create(difficulty, 4242L));
        }
    }

    @Test
    @DisplayName("the scramble is a non-identity permutation of the answer's letters")
    void scramblesArePermutations() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String scrambled = challenge.sequence().get(0).replace(" ", "");
                String answer = challenge.expectedAnswer();
                assertThat(sorted(scrambled)).as("seed %d %s", seed, difficulty).isEqualTo(sorted(answer));
                assertThat(scrambled).as("seed %d %s must differ from the answer", seed, difficulty)
                        .isNotEqualTo(answer);
            }
        }
    }

    @Test
    @DisplayName("exactly one option is a valid anagram, and lengths follow difficulty")
    void exactlyOneValidOption() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String answer = challenge.expectedAnswer();
                assertThat(new HashSet<>(challenge.options())).hasSize(4);
                assertThat(challenge.options().stream()
                        .filter(option -> sorted(option).equals(sorted(answer))))
                        .as("seed %d %s", seed, difficulty)
                        .containsExactly(answer);

                int expectedLength = switch (difficulty) {
                    case MEDIUM -> 6;
                    case HARD -> 7;
                    case ELITE -> 8;
                    case EASY -> answer.length();
                };
                if (difficulty == MissionDifficulty.EASY) {
                    assertThat(answer.length()).isIn(4, 5);
                } else {
                    assertThat(answer).as(difficulty.toString()).hasSize(expectedLength);
                }
            }
        }
    }
}
