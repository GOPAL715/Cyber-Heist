package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.HexPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HexPuzzleProviderTest {

    private final HexPuzzleProvider provider = new HexPuzzleProvider();

    private static int parseHex(String token) {
        return Integer.parseInt(token.substring(2), 16);
    }

    /** The test's own conversions over the shown tokens. */
    private static String expectedOf(MissionDifficulty difficulty, String shown) {
        return switch (difficulty) {
            case EASY, ELITE -> Integer.toString(parseHex(shown));
            case MEDIUM -> "0x" + Integer.toHexString(Integer.parseInt(shown)).toUpperCase();
            case HARD -> {
                String[] parts = shown.split(" \\+ ");
                yield Integer.toString(parseHex(parts[0]) + parseHex(parts[1]));
            }
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 707707L))
                    .isEqualTo(provider.create(difficulty, 707707L));
        }
    }

    @Test
    @DisplayName("answers are the exact conversions and sums in the asked base")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(expectedOf(difficulty, challenge.sequence().get(0)));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
