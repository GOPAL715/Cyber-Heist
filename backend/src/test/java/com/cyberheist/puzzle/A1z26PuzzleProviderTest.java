package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.A1z26PuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class A1z26PuzzleProviderTest {

    private final A1z26PuzzleProvider provider = new A1z26PuzzleProvider();

    /** The test's own A1Z26 encoding and decoding. */
    private static String encode(String word) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            if (i > 0) {
                out.append('-');
            }
            out.append(word.charAt(i) - 'A' + 1);
        }
        return out.toString();
    }

    private static String decode(String cipher) {
        StringBuilder out = new StringBuilder();
        for (String part : cipher.split("-")) {
            out.append((char) ('A' + Integer.parseInt(part) - 1));
        }
        return out.toString();
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 262626L))
                    .isEqualTo(provider.create(difficulty, 262626L));
        }
    }

    @Test
    @DisplayName("decode modes spell the word; encode mode spells the numbers")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String shown = challenge.sequence().get(0);

                if (difficulty == MissionDifficulty.HARD) {
                    assertThat(shown).as(where).matches("[A-Z]+");
                    assertThat(challenge.expectedAnswer())
                            .as(where)
                            .isEqualTo(encode(shown));
                } else {
                    assertThat(shown).as(where).matches("\\d+(?:-\\d+)*");
                    assertThat(decode(shown)).as(where).isEqualTo(challenge.expectedAnswer());
                    assertThat(challenge.expectedAnswer()).as(where).matches("[A-Z]+");
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
