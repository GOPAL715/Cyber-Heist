package com.cyberheist.boss;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.daily.DailyChallengeService;
import com.cyberheist.daily.DailyMetric;
import com.cyberheist.daily.PlayerDailyCounter;
import com.cyberheist.daily.PlayerDailyCounterRepository;
import com.cyberheist.game.GameProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The business timezone decides which day a boss stage is counted against.
 *
 * <p>"Today" is the server's answer, never the browser's, and the same rule the
 * mission path already follows. This suite runs the application under a business
 * timezone that is deliberately not the system's, so the assertion below is a real
 * test of the rule rather than a coincidence: the count has to land on the day
 * the <em>configured</em> zone says it is, and that day is deliberately a different
 * one from the day the system clock says.
 *
 * <p>Which zone is used is decided when the context starts, and it is chosen so
 * that the configured date differs from the system's date and so that the
 * configured zone's own midnight is at least three hours away. A day boundary
 * cannot therefore pass between the context starting and the test running, which
 * is what would otherwise make the comparison flaky once a day.
 */
class BossDailyMetricTimezoneIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private DailyChallengeService dailyChallenges;

    @Autowired
    private PlayerDailyCounterRepository counters;

    @Autowired
    private GameProperties gameProperties;

    @DynamicPropertySource
    static void businessTimezone(DynamicPropertyRegistry registry) {
        registry.add("app.game.timezone", BossDailyMetricTimezoneIntegrationTest::businessZone);
    }

    /**
     * A zone that is not the system's, chosen so that the two dates differ and the
     * zone's own midnight is comfortably ahead of now.
     *
     * <p>{@code Etc/GMT+12} is twelve hours behind UTC, so it names the previous
     * day for the first half of the UTC day and its own midnight falls at 12:00
     * UTC. {@code Pacific/Kiritimati} is fourteen hours ahead, so it names the
     * next day for the second half of the UTC day and its midnight falls at
     * 10:00 UTC. Between them they cover every hour, and whichever is chosen
     * leaves at least three hours before the configured day could roll over.
     */
    private static String businessZone() {
        int hour = Instant.now().atZone(ZoneOffset.UTC).getHour();
        return hour < 10 ? "Etc/GMT+12" : "Pacific/Kiritimati";
    }

    @Test
    @DisplayName("a boss stage is counted against the configured business day")
    void countFollowsTheConfiguredBusinessDay() throws Exception {
        String email = "bpm_tz@example.com";
        String token = signInNewPlayer("bpm_tz", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);

        ZoneId zone = ZoneId.of(gameProperties.timezone());
        LocalDate expected = LocalDate.ofInstant(Instant.now(), zone);
        LocalDate systemDate = LocalDate.ofInstant(Instant.now(), ZoneOffset.UTC);

        // The zone is in play: the configured business day is not the system's.
        assertThat(expected)
                .as("the configured zone must decide the day, and it must differ from the system's")
                .isNotEqualTo(systemDate);

        startBoss(token, bossId("THE_FIREWALL"));
        submitBossStage(token, email, correctBossAnswer(token, email));

        // The server's own answer agrees with the rule.
        assertThat(dailyChallenges.businessDate()).isEqualTo(expected);

        // And the count is filed under that day, and only that day.
        PlayerDailyCounter counter = counters
                .findByUserIdAndBusinessDateAndMetric(userId, expected, DailyMetric.PUZZLES_SOLVED)
                .orElseThrow(() -> new AssertionError("no counter for the configured business date"));

        assertThat(counter.getBusinessDate()).isEqualTo(expected);
        assertThat(counter.getValue()).isEqualTo(1);
        assertThat(counters.findByUserIdAndBusinessDate(userId, expected)).hasSize(1);
        assertThat(counters.findByUserIdAndBusinessDate(userId, systemDate))
                .as("the system's date must not have been credited instead")
                .isEmpty();

        // The daily page reports the same day, so the player and the counter
        // cannot disagree about which day it is.
        JsonNode daily = getData(token, "/api/v1/player/daily");
        assertThat(daily.path("date").asText()).isEqualTo(expected.toString());
    }
}
