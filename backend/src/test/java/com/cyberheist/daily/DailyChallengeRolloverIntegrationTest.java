package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.GameProperties;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * A business date's objectives are materialised once and then frozen.
 *
 * <p>{@link DailyChallengeService#forDate(LocalDate)} is the service boundary
 * that owns that contract: it takes the business date as a parameter, so the
 * test controls the day directly rather than waiting for a real midnight. The
 * derivation of that date from the configured clock and timezone is covered
 * separately by {@code BusinessCalendarTest}.
 *
 * <p>Two properties matter here. Asking for the same date twice must return the
 * rows the first request wrote, not a fresh draw; asking for the next date must
 * draw that date's deterministic set without touching yesterday's rows, which
 * stay readable exactly as they were.
 */
class DailyChallengeRolloverIntegrationTest extends IntegrationTestSupport {

    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 3, 10);

    @Autowired
    private DailyChallengeService dailyChallenges;

    @Autowired
    private DailyChallengeSelector selector;

    @Autowired
    private DailyChallengeDefinitionRepository definitions;

    @Autowired
    private GameProperties properties;

    @Test
    @DisplayName("reading the same business date again serves the same frozen rows")
    void sameDateIsFrozen() {
        List<DailyChallenge> materialised = dailyChallenges.forDate(FIRST_DAY);
        assertThat(materialised).hasSize(properties.challengesPerDay());

        List<DailyChallenge> stored = repositoryRows(FIRST_DAY);
        assertThat(stored).hasSize(materialised.size());
        assertThat(stored).allSatisfy(row ->
                assertThat(row.getChallengeDate()).isEqualTo(FIRST_DAY));
        assertThat(ids(stored)).doesNotHaveDuplicates();
        assertThat(codes(stored)).doesNotHaveDuplicates();

        List<DailyChallenge> repeated = dailyChallenges.forDate(FIRST_DAY);

        assertThat(ids(repeated)).containsExactlyElementsOf(ids(stored));
        assertThat(codes(repeated)).containsExactlyElementsOf(codes(stored));
        assertThat(repeated).extracting(DailyChallenge::getCreatedAt)
                .as("a repeated read must not rewrite the frozen rows")
                .containsExactlyElementsOf(stored.stream().map(DailyChallenge::getCreatedAt).toList());
    }

    @Test
    @DisplayName("the next business date gets its own set and leaves yesterday frozen")
    void nextDateGetsItsOwnSet() {
        LocalDate secondDay = FIRST_DAY.plusDays(1);
        dailyChallenges.forDate(FIRST_DAY);
        List<DailyChallenge> firstDayRows = repositoryRows(FIRST_DAY);

        List<String> expectedSecondDay = selector.select(secondDay,
                        properties.dailySeedKey(),
                        definitions.findByActiveTrueOrderBySortOrderAsc(),
                        properties.challengesPerDay())
                .stream()
                .map(DailyChallengeDefinition::getCode)
                .toList();

        List<DailyChallenge> secondDayResult = dailyChallenges.forDate(secondDay);
        assertThat(secondDayResult).extracting(DailyChallenge::getCode)
                .as("the new date must be drawn from the selector's deterministic pick")
                .containsExactlyInAnyOrderElementsOf(expectedSecondDay);

        List<DailyChallenge> secondDayRows = repositoryRows(secondDay);
        assertThat(secondDayRows).extracting(DailyChallenge::getCode)
                .containsExactlyInAnyOrderElementsOf(expectedSecondDay);
        assertThat(secondDayRows).allSatisfy(row ->
                assertThat(row.getChallengeDate()).isEqualTo(secondDay));
        assertThat(ids(secondDayRows)).doesNotHaveDuplicates();
        assertThat(ids(secondDayRows)).doesNotContainAnyElementsOf(ids(firstDayRows));

        // Yesterday is still its own frozen set, not a view onto today's rows.
        List<DailyChallenge> firstDayAfterRollover = repositoryRows(FIRST_DAY);
        assertThat(ids(firstDayAfterRollover)).containsExactlyElementsOf(ids(firstDayRows));
        assertThat(codes(firstDayAfterRollover)).containsExactlyElementsOf(codes(firstDayRows));
        assertThat(firstDayAfterRollover).extracting(DailyChallenge::getCreatedAt)
                .containsExactlyElementsOf(
                        firstDayRows.stream().map(DailyChallenge::getCreatedAt).toList());
    }

    /** The rows stored for a date, in the order the service serves them. */
    private List<DailyChallenge> repositoryRows(LocalDate date) {
        return dailyChallengeRepository.findByChallengeDateOrderByCodeAsc(date);
    }

    private static List<UUID> ids(List<DailyChallenge> rows) {
        return rows.stream().map(DailyChallenge::getId).toList();
    }

    private static List<String> codes(List<DailyChallenge> rows) {
        return rows.stream().map(DailyChallenge::getCode).toList();
    }
}
