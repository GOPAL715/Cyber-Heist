package com.cyberheist.duel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.BusinessCalendar;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/**
 * Head-to-head duel records (Phase 25): derived live from the pair's
 * decided duels in either direction, mirrored from the other seat, and
 * zeroed (never invented) for pairs who have never met.
 */
class HeadToHeadIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private DuelRepository duelRepository;

    @Autowired
    private BusinessCalendar calendar;

    private void decidedDuel(UUID challengerId, UUID opponentId, UUID winnerId, Instant completedAt) {
        Duel duel = new Duel(UUID.randomUUID(), challengerId, opponentId,
                PuzzleType.CIPHER, MissionDifficulty.EASY);
        duel.activate(completedAt.minus(Duration.ofHours(1)));
        duel.complete(winnerId, completedAt);
        duelRepository.saveAndFlush(duel);
    }

    private JsonNode headToHead(String token, UUID opponentId) throws Exception {
        return getData(token, "/api/v1/player/duels/head-to-head/" + opponentId);
    }

    @Test
    @DisplayName("record, streak and recent meetings derive from decided duels in either direction")
    void recordDerivedFromDecidedDuels() throws Exception {
        String tokenA = signInNewPlayer("h2h_alpha", "h2h_alpha@example.com");
        String tokenB = signInNewPlayer("h2h_beta", "h2h_beta@example.com");
        UUID a = userIdOf("h2h_alpha@example.com");
        UUID b = userIdOf("h2h_beta@example.com");

        // All inside the current business week: the tournament settlement
        // test owns last week's duels exclusively, and these fixtures must
        // never leak into its (or any past) season window.
        java.time.Instant monday = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                .atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        decidedDuel(a, b, null, monday.plus(Duration.ofHours(1)));    // draw
        decidedDuel(b, a, b, monday.plus(Duration.ofHours(2)));       // B wins
        decidedDuel(a, b, a, monday.plus(Duration.ofHours(3)));       // A wins
        decidedDuel(b, a, a, monday.plus(Duration.ofHours(4)));       // A wins (reverse seat)
        decidedDuel(a, b, a, monday.plus(Duration.ofHours(5)));       // A wins
        // An undecided meeting does not count.
        duelRepository.saveAndFlush(new Duel(UUID.randomUUID(), a, b, PuzzleType.CIPHER, MissionDifficulty.EASY));

        JsonNode fromA = headToHead(tokenA, b);
        assertThat(fromA.path("opponentUsername").asText()).isEqualTo("h2h_beta");
        assertThat(fromA.path("played").asLong()).isEqualTo(5);
        assertThat(fromA.path("wins").asLong()).isEqualTo(3);
        assertThat(fromA.path("losses").asLong()).isEqualTo(1);
        assertThat(fromA.path("draws").asLong()).isEqualTo(1);
        assertThat(fromA.path("winRate").asDouble()).isEqualTo(0.6);
        assertThat(fromA.path("streakType").asText()).isEqualTo("WIN");
        assertThat(fromA.path("streakCount").asLong()).isEqualTo(3);
        assertThat(fromA.at("/lastMeeting/winnerUsername").asText()).isEqualTo("h2h_alpha");

        // One season only: every fixture duel sits in the current week.
        JsonNode seasons = fromA.path("seasons");
        assertThat(seasons).hasSize(1);
        assertThat(seasons.get(0).path("seasonStart").asText())
                .isEqualTo(calendar.currentSeasonStart().toString());
        assertThat(seasons.get(0).path("played").asLong()).isEqualTo(5);
        assertThat(seasons.get(0).path("wins").asLong()).isEqualTo(3);

        JsonNode recent = fromA.path("recentMeetings");
        assertThat(recent).hasSize(5);
        assertThat(recent.get(0).path("winnerUsername").asText()).isEqualTo("h2h_alpha");
        assertThat(recent.get(3).path("winnerUsername").asText()).isEqualTo("h2h_beta");
        assertThat(recent.get(4).has("winnerUsername")).isFalse(); // the draw

        // The same record mirrored from the other seat.
        JsonNode fromB = headToHead(tokenB, a);
        assertThat(fromB.path("played").asLong()).isEqualTo(5);
        assertThat(fromB.path("wins").asLong()).isEqualTo(1);
        assertThat(fromB.path("losses").asLong()).isEqualTo(3);
        assertThat(fromB.path("winRate").asDouble()).isEqualTo(0.2);
        assertThat(fromB.path("streakType").asText()).isEqualTo("LOSS");
        assertThat(fromB.path("streakCount").asLong()).isEqualTo(3);
    }

    @Test
    @DisplayName("seasons split the record by tournament week, newest first")
    void seasonsSplitByWeek() throws Exception {
        String tokenA = signInNewPlayer("rival_a", "rival_a@example.com");
        signInNewPlayer("rival_b", "rival_b@example.com");
        UUID a = userIdOf("rival_a@example.com");
        UUID b = userIdOf("rival_b@example.com");

        // Three seasons ago: split 1-1. This season: A sweeps both meetings.
        // (Not last week - the tournament settlement test owns it - and not
        // two weeks ago either: the tournament history test owns that
        // season's settlement, and a rival duel settling it first would
        // freeze the season without its fixtures.)
        java.time.LocalDate threeWeeksAgo = calendar.currentSeasonStart().minusWeeks(3);
        Instant then = calendar.startOfSeason(threeWeeksAgo).plus(Duration.ofHours(1));
        decidedDuel(a, b, a, then);
        decidedDuel(b, a, b, then.plus(Duration.ofHours(1)));

        Instant now = calendar.startOfSeason(calendar.currentSeasonStart()).plus(Duration.ofHours(1));
        decidedDuel(b, a, a, now);
        decidedDuel(a, b, a, now.plus(Duration.ofHours(1)));

        JsonNode record = headToHead(tokenA, b);
        assertThat(record.path("played").asLong()).isEqualTo(4); // totals include both seasons

        JsonNode seasons = record.path("seasons");
        assertThat(seasons).hasSize(2);
        assertThat(seasons.get(0).path("seasonStart").asText())
                .isEqualTo(calendar.currentSeasonStart().toString());
        assertThat(seasons.get(0).path("played").asLong()).isEqualTo(2);
        assertThat(seasons.get(0).path("wins").asLong()).isEqualTo(2);
        assertThat(seasons.get(0).path("losses").asLong()).isZero();
        assertThat(seasons.get(1).path("seasonStart").asText()).isEqualTo(threeWeeksAgo.toString());
        assertThat(seasons.get(1).path("played").asLong()).isEqualTo(2);
        assertThat(seasons.get(1).path("wins").asLong()).isEqualTo(1);
        assertThat(seasons.get(1).path("losses").asLong()).isEqualTo(1);
        assertThat(seasons.get(1).path("draws").asLong()).isZero();
    }

    @Test
    @DisplayName("a pair who never met reads as zeroes with no streak and no meetings")
    void neverMetReadsZeros() throws Exception {
        String tokenA = signInNewPlayer("h2h_solo", "h2h_solo@example.com");
        signInNewPlayer("h2h_other", "h2h_other@example.com");

        JsonNode record = headToHead(tokenA, userIdOf("h2h_other@example.com"));

        assertThat(record.path("played").asLong()).isZero();
        assertThat(record.path("winRate").asDouble()).isZero();
        assertThat(record.path("streakType").asText()).isEqualTo("NONE");
        assertThat(record.path("streakCount").asLong()).isZero();
        assertThat(record.path("lastMeeting").isNull() || record.path("lastMeeting").isMissingNode()).isTrue();
        assertThat(record.path("recentMeetings")).isEmpty();
        assertThat(record.path("seasons")).isEmpty();
    }

    @Test
    @DisplayName("unknown opponents 404 and querying yourself is refused")
    void unknownAndSelfRejected() throws Exception {
        String token = signInNewPlayer("h2h_self", "h2h_self@example.com");
        UUID self = userIdOf("h2h_self@example.com");

        mockMvc.perform(authGet("/api/v1/player/duels/head-to-head/" + randomUuid(), token))
                .andExpect(status().isNotFound());
        mockMvc.perform(authGet("/api/v1/player/duels/head-to-head/" + self, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You cannot duel yourself"));
    }
}
