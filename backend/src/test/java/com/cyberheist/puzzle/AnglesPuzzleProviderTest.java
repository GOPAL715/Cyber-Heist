package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.AnglesPuzzleProvider;
import java.util.HashSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnglesPuzzleProviderTest {

    private final AnglesPuzzleProvider provider = new AnglesPuzzleProvider();

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    /** The test's own simplified pi fraction for a degree measure. */
    private static String piFraction(int degrees) {
        int divisor = gcd(degrees, 180);
        int numerator = degrees / divisor;
        int denominator = 180 / divisor;
        if (denominator == 1) {
            return numerator == 1 ? "π" : numerator + "π";
        }
        return numerator == 1 ? "π/" + denominator : numerator + "π/" + denominator;
    }

    /** Parses "3π/2", "π", "2π", "π/4" back to degrees via the coefficient ratio. */
    private static int degreesOfPiFraction(String token) {
        String body = token.replace("π", "");
        int numerator;
        int denominator;
        if (body.isEmpty()) {
            numerator = 1;
            denominator = 1;
        } else if (body.startsWith("/")) {
            numerator = 1;
            denominator = Integer.parseInt(body.substring(1));
        } else if (body.contains("/")) {
            String[] parts = body.split("/");
            numerator = Integer.parseInt(parts[0]);
            denominator = Integer.parseInt(parts[1]);
        } else {
            numerator = Integer.parseInt(body);
            denominator = 1;
        }
        return numerator * 180 / denominator;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 343434L))
                    .isEqualTo(provider.create(difficulty, 343434L));
        }
    }

    @Test
    @DisplayName("answers are the exact conversions both ways, pi fractions included")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String shown = challenge.sequence().get(0);

                switch (difficulty) {
                    case EASY -> {
                        int degrees = Integer.parseInt(shown.replace("°", ""));
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(piFraction(degrees));
                    }
                    case MEDIUM -> assertThat(Integer.parseInt(challenge.expectedAnswer()))
                            .as(where)
                            .isEqualTo(degreesOfPiFraction(shown));
                    case HARD -> {
                        int degrees = Integer.parseInt(shown.replace("°", ""));
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(String.format("%.2frad", degrees * Math.PI / 180));
                    }
                    case ELITE -> {
                        double radians = Double.parseDouble(shown.replace("rad", ""));
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(Integer.toString((int) Math.round(radians * 180 / Math.PI)));
                    }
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
