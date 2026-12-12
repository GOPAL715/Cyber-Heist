package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.DistancePuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DistancePuzzleProviderTest {

    private final DistancePuzzleProvider provider = new DistancePuzzleProvider();

    private static int[] parsePoint(String token) {
        String cleaned = token.replace("(", "").replace(")", "");
        String[] parts = cleaned.split(",");
        return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
    }

    private static String formatHalf(int doubled) {
        if (doubled % 2 == 0) {
            return Integer.toString(doubled / 2);
        }
        int magnitude = Math.abs(doubled);
        String body = (magnitude / 2) + ".5";
        return doubled < 0 ? "-" + body : body;
    }

    /** The test's own geometry over the shown points. */
    private static String expectedOf(MissionDifficulty difficulty, String first, String second) {
        int[] a = parsePoint(first);
        int[] b = parsePoint(second);
        if (difficulty == MissionDifficulty.MEDIUM) {
            return "(" + formatHalf(a[0] + b[0]) + ", " + formatHalf(a[1] + b[1]) + ")";
        }
        long dx = b[0] - a[0];
        long dy = b[1] - a[1];
        long squared = dx * dx + dy * dy;
        long root = (long) Math.sqrt(squared);
        assertThat(root * root).as("distance must be exact for " + first + " " + second).isEqualTo(squared);
        return Long.toString(root);
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 515151L))
                    .isEqualTo(provider.create(difficulty, 515151L));
        }
    }

    @Test
    @DisplayName("answers are the true distances and midpoints of the shown points")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(expectedOf(difficulty, challenge.sequence().get(0), challenge.sequence().get(1)));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
