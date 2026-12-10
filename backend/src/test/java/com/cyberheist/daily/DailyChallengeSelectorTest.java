package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * How today's objectives are chosen.
 *
 * <p>Selection has no randomness at run time: the same date and key must always
 * produce the same set, and a different date must produce a different one, or the
 * "daily" rotation would be neither daily nor shared between players. These are
 * pure-function tests - {@code select} reads no clock and touches no database - so
 * they pin the algorithm without a Spring context.
 */
class DailyChallengeSelectorTest {

    private final DailyChallengeSelector selector = new DailyChallengeSelector();

    private static final LocalDate DAY = LocalDate.of(2026, 1, 15);
    private static final String KEY = "cyber-heist";

    @Test
    @DisplayName("the same date and key always draw the same set, in the same order")
    void sameDateAndKeyAreReproducible() {
        List<DailyChallengeDefinition> pool = pool(9);

        List<DailyChallengeDefinition> first = selector.select(DAY, KEY, pool, 3);
        List<DailyChallengeDefinition> second = selector.select(DAY, KEY, pool, 3);

        assertThat(first).containsExactlyElementsOf(second);
    }

    @Test
    @DisplayName("a day draws distinct objectives and exactly the requested number")
    void drawsDistinctObjectivesOfTheRequestedSize() {
        List<DailyChallengeDefinition> pool = pool(9);

        List<DailyChallengeDefinition> drawn = selector.select(DAY, KEY, pool, 3);

        assertThat(drawn).hasSize(3);
        // Distinct by identity, which is what "no objective twice in one day" means.
        assertThat(drawn).doesNotHaveDuplicates();
        assertThat(pool).containsAll(drawn);
    }

    @Test
    @DisplayName("rotating the seed key re-cuts the rotation")
    void seedKeyShiftsTheRotation() {
        assertThat(selector.seedFor(DAY, "alpha")).isNotEqualTo(selector.seedFor(DAY, "beta"));
    }

    @Test
    @DisplayName("consecutive dates do not draw the same set")
    void consecutiveDatesDiffer() {
        List<DailyChallengeDefinition> pool = pool(9);
        List<DailyChallengeDefinition> today = selector.select(DAY, KEY, pool, 3);

        // Any single pair could coincide by chance, so the property is asserted over
        // a run of dates: over a week the rotation has to move.
        boolean moved = IntStream.rangeClosed(1, 6).anyMatch(offset ->
                !selector.select(DAY.plusDays(offset), KEY, pool, 3).equals(today));

        assertThat(moved).as("the rotation should change across a week").isTrue();
    }

    @Test
    @DisplayName("a pool smaller than a day's set yields the whole pool, not a failure")
    void shortPoolYieldsEverythingAvailable() {
        List<DailyChallengeDefinition> pool = pool(2);

        assertThat(selector.select(DAY, KEY, pool, 3)).hasSize(2);
    }

    /**
     * A stand-in pool of distinct definitions.
     *
     * <p>The selector only reads identity and order from a definition, so the
     * fields do not need populating; the JPA no-arg constructor is reached
     * reflectively rather than adding a test-only factory to a production entity.
     */
    private static List<DailyChallengeDefinition> pool(int size) {
        try {
            Constructor<DailyChallengeDefinition> ctor =
                    DailyChallengeDefinition.class.getDeclaredConstructor();
            ctor.setAccessible(true);
            List<DailyChallengeDefinition> pool = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                pool.add(ctor.newInstance());
            }
            return pool;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Unable to build a definition pool for the test", ex);
        }
    }
}
