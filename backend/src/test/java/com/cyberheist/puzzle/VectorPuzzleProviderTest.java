package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.VectorPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VectorPuzzleProviderTest {

    private static final Pattern POINT = Pattern.compile("^\\((-?\\d+), (-?\\d+)\\)$");

    private final VectorPuzzleProvider provider = new VectorPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 1618L))
                    .isEqualTo(provider.create(difficulty, 1618L));
        }
    }

    @Test
    @DisplayName("the answer re-derives from the shown vectors by the titled operation")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                int[] a = point(challenge.sequence().get(0));
                int[] b = point(challenge.sequence().get(1));
                assertThat(a).as(where + " first vector must not be zero").isNotEqualTo(new int[]{0, 0});
                assertThat(b).as(where + " second vector must not be zero").isNotEqualTo(new int[]{0, 0});

                String expected = switch (challenge.title()) {
                    case "Add vectors" -> "(" + (a[0] + b[0]) + ", " + (a[1] + b[1]) + ")";
                    case "Dot product" -> Integer.toString(a[0] * b[0] + a[1] * b[1]);
                    default -> {
                        int dx = a[0] - b[0];
                        int dy = a[1] - b[1];
                        long squared = (long) dx * dx + (long) dy * dy;
                        long root = Math.round(Math.sqrt(squared));
                        assertThat(root * root).as(where + " magnitude must be whole").isEqualTo(squared);
                        yield Long.toString(root);
                    }
                };
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }

    private static int[] point(String token) {
        Matcher matcher = POINT.matcher(token);
        if (!matcher.matches()) {
            throw new AssertionError("not a point token: " + token);
        }
        return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))};
    }
}
