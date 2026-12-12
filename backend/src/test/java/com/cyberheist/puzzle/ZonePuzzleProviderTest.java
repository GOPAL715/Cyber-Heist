package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.ZonePuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ZonePuzzleProviderTest {

    private final ZonePuzzleProvider provider = new ZonePuzzleProvider();

    private static int parseClock(String token) {
        String[] parts = token.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private static String formatClock(int minutesOfDay) {
        int wrapped = Math.floorMod(minutesOfDay, 1440);
        return String.format("%02d:%02d", wrapped / 60, wrapped % 60);
    }

    private static int parseOffset(String label) {
        if (label.equals("UTC")) {
            return 0;
        }
        String rest = label.substring(3);
        int sign = rest.startsWith("-") ? -1 : 1;
        String body = rest.substring(1);
        if (body.contains(":")) {
            String[] parts = body.split(":");
            return sign * (Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]));
        }
        return sign * Integer.parseInt(body) * 60;
    }

    /** The test's own conversion through UTC minutes. */
    private static String expectedOf(List<String> tokens) {
        int start = parseClock(tokens.get(0));
        if (tokens.size() == 3) {
            return formatClock(start + parseOffset(tokens.get(1)));
        }
        return formatClock(start - parseOffset(tokens.get(1)) + parseOffset(tokens.get(2)));
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 171717L))
                    .isEqualTo(provider.create(difficulty, 171717L));
        }
    }

    @Test
    @DisplayName("answers are the exact local times, wrapping at the day line")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");
                if (difficulty == MissionDifficulty.ELITE) {
                    assertThat(tokens).as(where).hasSize(4);
                } else {
                    assertThat(tokens).as(where).hasSize(3);
                }
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(expectedOf(tokens));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
