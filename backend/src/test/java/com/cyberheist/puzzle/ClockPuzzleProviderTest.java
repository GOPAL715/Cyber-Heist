package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.ClockPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClockPuzzleProviderTest {

    private final ClockPuzzleProvider provider = new ClockPuzzleProvider();

    private static int parseTime(String token) {
        String[] parts = token.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private static String formatClock(int minutesOfDay) {
        return String.format("%02d:%02d", minutesOfDay / 60, minutesOfDay % 60);
    }

    private static String formatDuration(int minutes) {
        return (minutes / 60) + ":" + String.format("%02d", minutes % 60);
    }

    /** The test's own reading of the shown tokens, independent of the provider's arithmetic. */
    private static String expectedAnswer(List<String> tokens) {
        String middle = tokens.get(1);
        if (middle.startsWith("+")) {
            int duration = Integer.parseInt(middle.substring(1, middle.length() - 1));
            return formatClock((parseTime(tokens.get(0)) + duration) % 1440);
        }
        if (middle.startsWith("-")) {
            int duration = Integer.parseInt(middle.substring(1, middle.length() - 1));
            return formatClock((parseTime(tokens.get(0)) - duration + 1440) % 1440);
        }
        int elapsed = (parseTime(tokens.get(1)) - parseTime(tokens.get(0)) + 1440) % 1440;
        return formatDuration(elapsed);
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 999L))
                    .isEqualTo(provider.create(difficulty, 999L));
        }
    }

    @Test
    @DisplayName("answers match the shown arithmetic, and ELITE always crosses midnight")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");

                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(expectedAnswer(challenge.sequence()));

                switch (difficulty) {
                    case EASY -> assertThat(challenge.sequence().get(1)).as(where).startsWith("+");
                    case MEDIUM -> assertThat(challenge.sequence().get(1)).as(where).startsWith("-");
                    case HARD -> assertThat(parseTime(challenge.sequence().get(1)))
                            .as(where + " same-day elapsed runs forwards")
                            .isGreaterThan(parseTime(challenge.sequence().get(0)));
                    case ELITE -> assertThat(parseTime(challenge.sequence().get(1)))
                            .as(where + " ELITE elapsed crosses midnight")
                            .isLessThan(parseTime(challenge.sequence().get(0)));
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
