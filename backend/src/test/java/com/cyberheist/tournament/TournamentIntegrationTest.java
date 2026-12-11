package com.cyberheist.tournament;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.duel.Duel;
import com.cyberheist.duel.DuelRepository;
import com.cyberheist.game.BusinessCalendar;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.puzzle.PuzzleType;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

/**
 * Weekly tournaments (Phase 18): standings derived from decided duels,
 * and the exactly-once settlement of an ended season's top three.
 *
 * <p>Fixtures are seeded far above anything gameplay in the shared suite
 * database produces (the same approach the leaderboard fixtures take), so
 * ranks are asserted relatively through each player's own {@code self} row
 * rather than by assuming an empty board. The previous-season test is the
 * only one that writes last week's duels, which is what makes its
 * settlement standings exact.
 */
class TournamentIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private DuelRepository duelRepository;

    @Autowired
    private BusinessCalendar calendar;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private List<Duel> decidedDuels = new ArrayList<>();

    /** Queues a decided duel; call {@link #flushDuels()} to persist the batch. */
    private void recordDecidedDuel(UUID challengerId, UUID opponentId, UUID winnerId, Instant completedAt) {
        Duel duel = new Duel(UUID.randomUUID(), challengerId, opponentId,
                PuzzleType.CIPHER, MissionDifficulty.EASY);
        duel.activate(completedAt.minus(Duration.ofHours(1)));
        duel.complete(winnerId, completedAt);
        decidedDuels.add(duel);
    }

    private void recordWins(UUID winnerId, UUID loserId, int wins, Instant firstCompletedAt) {
        for (int i = 0; i < wins; i++) {
            recordDecidedDuel(winnerId, loserId, winnerId, firstCompletedAt.plus(Duration.ofMinutes(i)));
        }
    }

    private void flushDuels() {
        duelRepository.saveAll(decidedDuels);
        duelRepository.flush();
        decidedDuels = new ArrayList<>();
    }

    private JsonNode currentSeason(String token) throws Exception {
        return getData(token, "/api/v1/player/tournaments/current");
    }

    private JsonNode season(String token, LocalDate seasonStart) throws Exception {
        return getData(token, "/api/v1/player/tournaments/" + seasonStart);
    }

    private boolean ownsTitle(JsonNode flair, String code) {
        for (JsonNode title : flair.path("titles")) {
            if (code.equals(title.path("code").asText())) {
                return title.path("owned").asBoolean();
            }
        }
        return false;
    }

    private JsonNode entryOf(JsonNode season, String username) {
        for (JsonNode entry : season.path("entries")) {
            if (username.equals(entry.path("username").asText())) {
                return entry;
            }
        }
        return null;
    }

    @Test
    @DisplayName("live standings are derived from this season's decided duels (win 3, draw 1)")
    void liveStandingsDerivedFromDecidedDuels() throws Exception {
        String tokenA = signInNewPlayer("tourn_a", "tourn_a@example.com");
        String tokenB = signInNewPlayer("tourn_b", "tourn_b@example.com");
        String tokenC = signInNewPlayer("tourn_c", "tourn_c@example.com");
        UUID a = userIdOf("tourn_a@example.com");
        UUID b = userIdOf("tourn_b@example.com");
        UUID c = userIdOf("tourn_c@example.com");

        Instant monday = calendar.startOfSeason(calendar.currentSeasonStart()).plus(Duration.ofHours(1));
        recordWins(a, b, 30, monday);
        recordWins(b, c, 20, monday.plus(Duration.ofHours(2)));
        recordWins(c, a, 10, monday.plus(Duration.ofHours(3)));
        for (int i = 0; i < 2; i++) {
            recordDecidedDuel(a, c, null, monday.plus(Duration.ofHours(4)).plus(Duration.ofMinutes(i)));
        }
        // Boundary proof: a duel decided next season is not this season's,
        // however decisive. (Last season's boundary is the settlement test.)
        recordDecidedDuel(a, c, a, calendar.startOfNextSeason(calendar.currentSeasonStart()));
        flushDuels();

        // An undecided duel between the same pair changes nothing.
        Duel open = new Duel(UUID.randomUUID(), a, c, PuzzleType.CIPHER, MissionDifficulty.EASY);
        open.activate(monday.plus(Duration.ofHours(5)));
        duelRepository.saveAndFlush(open);

        JsonNode season = currentSeason(tokenA);
        assertThat(season.path("seasonStart").asText()).isEqualTo(calendar.currentSeasonStart().toString());
        assertThat(season.path("seasonEnd").asText())
                .isEqualTo(calendar.currentSeasonStart().plusWeeks(1).toString());
        assertThat(season.path("status").asText()).isEqualTo("LIVE");
        assertThat(season.path("awards").size()).isZero();
        assertThat(season.at("/prizeCatalogue/0/coins").asLong()).isEqualTo(1000);
        assertThat(season.at("/prizeCatalogue/2/experience").asLong()).isEqualTo(150);

        JsonNode selfA = season.path("self");
        assertThat(selfA.path("username").asText()).isEqualTo("tourn_a");
        assertThat(selfA.path("points").asLong()).isEqualTo(30L * 3 + 2);
        assertThat(selfA.path("wins").asLong()).isEqualTo(30);
        assertThat(selfA.path("losses").asLong()).isEqualTo(10);
        assertThat(selfA.path("draws").asLong()).isEqualTo(2);
        assertThat(selfA.path("played").asLong()).isEqualTo(42);
        assertThat(selfA.path("prizeRank").asInt()).isEqualTo(1);
        assertThat(selfA.path("prizeCoins").asLong()).isEqualTo(1000);

        JsonNode selfB = currentSeason(tokenB).path("self");
        assertThat(selfB.path("points").asLong()).isEqualTo(60);
        assertThat(selfB.path("prizeRank").asInt()).isEqualTo(2);
        assertThat(selfB.path("prizeExperience").asLong()).isEqualTo(300);

        JsonNode selfC = currentSeason(tokenC).path("self");
        assertThat(selfC.path("points").asLong()).isEqualTo(10L * 3 + 2);
        assertThat(selfC.path("prizeRank").asInt()).isEqualTo(3);

        // Relative order in the shared database: A ahead of B ahead of C.
        assertThat(selfA.path("rank").asLong()).isLessThan(selfB.path("rank").asLong());
        assertThat(selfB.path("rank").asLong()).isLessThan(selfC.path("rank").asLong());

        JsonNode entryA = entryOf(season, "tourn_a");
        assertThat(entryA).isNotNull();
        assertThat(entryA.path("rank").asLong()).isEqualTo(1);
    }

    @Test
    @DisplayName("an ended season settles once: top three paid, snapshot kept, repeat reads pay nothing")
    void endedSeasonSettlesTopThreeExactlyOnce() throws Exception {
        String tokenP1 = signInNewPlayer("tourn_p1", "tourn_p1@example.com");
        String tokenP2 = signInNewPlayer("tourn_p2", "tourn_p2@example.com");
        signInNewPlayer("tourn_p3", "tourn_p3@example.com");
        String tokenP4 = signInNewPlayer("tourn_p4", "tourn_p4@example.com");
        UUID p1 = userIdOf("tourn_p1@example.com");
        UUID p2 = userIdOf("tourn_p2@example.com");
        UUID p3 = userIdOf("tourn_p3@example.com");
        UUID p4 = userIdOf("tourn_p4@example.com");

        LocalDate previousMonday = calendar.currentSeasonStart().minusWeeks(1);
        Instant tuesday = calendar.startOfSeason(previousMonday).plus(Duration.ofDays(1));
        recordWins(p1, p2, 3, tuesday);
        recordWins(p2, p3, 2, tuesday.plus(Duration.ofHours(1)));
        recordWins(p3, p4, 1, tuesday.plus(Duration.ofHours(2)));
        recordDecidedDuel(p4, p1, null, tuesday.plus(Duration.ofHours(3))); // P4's only point.
        flushDuels();

        PlayerProfile p1Before = profileOf("tourn_p1@example.com");
        PlayerProfile p2Before = profileOf("tourn_p2@example.com");
        PlayerProfile p3Before = profileOf("tourn_p3@example.com");
        PlayerProfile p4Before = profileOf("tourn_p4@example.com");

        JsonNode settled = season(tokenP2, previousMonday);
        assertThat(settled.path("seasonStart").asText()).isEqualTo(previousMonday.toString());
        assertThat(settled.path("status").asText()).isEqualTo("SETTLED");

        // The awards are the settlement snapshot: ranks, points, wins, and
        // the amounts actually credited (fresh players: no bonuses).
        JsonNode awards = settled.path("awards");
        assertThat(awards.size()).isEqualTo(3);
        assertThat(awards.get(0).path("username").asText()).isEqualTo("tourn_p1");
        assertThat(awards.get(0).path("prizeRank").asInt()).isEqualTo(1);
        assertThat(awards.get(0).path("points").asInt()).isEqualTo(10);
        assertThat(awards.get(0).path("wins").asInt()).isEqualTo(3);
        assertThat(awards.get(0).path("coinsAwarded").asLong()).isEqualTo(1000);
        assertThat(awards.get(0).path("experienceAwarded").asLong()).isEqualTo(500);
        assertThat(awards.get(1).path("username").asText()).isEqualTo("tourn_p2");
        assertThat(awards.get(1).path("coinsAwarded").asLong()).isEqualTo(600);
        assertThat(awards.get(2).path("username").asText()).isEqualTo("tourn_p3");
        assertThat(awards.get(2).path("coinsAwarded").asLong()).isEqualTo(300);
        assertThat(awards.get(2).path("experienceAwarded").asLong()).isEqualTo(150);

        // Balances moved by exactly the prizes - and P4, winless, got nothing.
        assertThat(profileOf("tourn_p1@example.com").getCoins() - p1Before.getCoins()).isEqualTo(1000);
        assertThat(profileOf("tourn_p1@example.com").getExperience() - p1Before.getExperience()).isEqualTo(500);
        assertThat(profileOf("tourn_p2@example.com").getCoins() - p2Before.getCoins()).isEqualTo(600);
        assertThat(profileOf("tourn_p3@example.com").getCoins() - p3Before.getCoins()).isEqualTo(300);
        assertThat(profileOf("tourn_p4@example.com").getCoins()).isEqualTo(p4Before.getCoins());
        assertThat(profileOf("tourn_p4@example.com").getExperience()).isEqualTo(p4Before.getExperience());

        // The winless fourth place still has a standing, just no prize tier.
        JsonNode selfP4 = season(tokenP4, previousMonday).path("self");
        assertThat(selfP4.path("rank").asLong()).isEqualTo(4);
        assertThat(selfP4.path("points").asLong()).isEqualTo(1);
        assertThat(selfP4.path("prizeRank").asInt()).isZero();

        // The settlement also minted wearable titles (Phase 19): the winner
        // owns Circuit Champion (and Podium Finisher), the runner-up only
        // the podium - derived from these very award rows, no extra grant.
        JsonNode winnerFlair = getData(tokenP1, "/api/v1/player/flair");
        assertThat(ownsTitle(winnerFlair, "CIRCUIT_CHAMPION")).isTrue();
        assertThat(ownsTitle(winnerFlair, "PODIUM_FINISH")).isTrue();
        assertThat(ownsTitle(winnerFlair, "THREE_TIME_CHAMPION")).isFalse();
        JsonNode runnerUpFlair = getData(tokenP2, "/api/v1/player/flair");
        assertThat(ownsTitle(runnerUpFlair, "PODIUM_FINISH")).isTrue();
        assertThat(ownsTitle(runnerUpFlair, "CIRCUIT_CHAMPION")).isFalse();

        // Repeat reads - of the settled season and of the live one - pay nothing again.
        season(tokenP1, previousMonday);
        currentSeason(tokenP1);
        assertThat(profileOf("tourn_p1@example.com").getCoins() - p1Before.getCoins()).isEqualTo(1000);
        assertThat(profileOf("tourn_p1@example.com").getExperience() - p1Before.getExperience()).isEqualTo(500);
        Long awardRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tournament_prize_awards WHERE season_start = ?",
                Long.class, java.sql.Date.valueOf(previousMonday));
        assertThat(awardRows).isEqualTo(3L);
        Long settlementRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tournament_settlements WHERE season_start = ?",
                Long.class, java.sql.Date.valueOf(previousMonday));
        assertThat(settlementRows).isEqualTo(1L);
    }

    private JsonNode historyEntry(JsonNode history, String seasonStart) {
        for (JsonNode entry : history) {
            if (seasonStart.equals(entry.path("seasonStart").asText())) {
                return entry;
            }
        }
        return null;
    }

    @Test
    @DisplayName("history lists the caller's seasons newest first, with settled amounts credited")
    void historyAcrossSeasons() throws Exception {
        String tokenH1 = signInNewPlayer("hist_h1", "hist_h1@example.com");
        String tokenH3 = signInNewPlayer("hist_h3", "hist_h3@example.com");
        signInNewPlayer("hist_h2", "hist_h2@example.com");
        UUID h1 = userIdOf("hist_h1@example.com");
        UUID h2 = userIdOf("hist_h2@example.com");
        UUID h3 = userIdOf("hist_h3@example.com");

        // Two seasons ago is this test's own settled history: H1 wins it,
        // H2 is second, H3's only point is a draw (no prize).
        LocalDate twoWeeksAgo = calendar.currentSeasonStart().minusWeeks(2);
        Instant tuesday = calendar.startOfSeason(twoWeeksAgo).plus(Duration.ofDays(1));
        recordWins(h1, h2, 2, tuesday);
        recordWins(h2, h3, 1, tuesday.plus(Duration.ofHours(1)));
        recordDecidedDuel(h3, h1, null, tuesday.plus(Duration.ofHours(2)));
        // This season: a single H1 win, still live.
        recordWins(h1, h2, 1, calendar.startOfSeason(calendar.currentSeasonStart()).plus(Duration.ofHours(1)));
        flushDuels();

        JsonNode history = getData(tokenH1, "/api/v1/player/tournaments/mine/history");
        assertThat(history.size()).isGreaterThanOrEqualTo(2);

        JsonNode twoWeeks = historyEntry(history, twoWeeksAgo.toString());
        assertThat(twoWeeks).isNotNull();
        assertThat(twoWeeks.path("status").asText()).isEqualTo("SETTLED");
        assertThat(twoWeeks.path("rank").asLong()).isEqualTo(1);
        assertThat(twoWeeks.path("points").asLong()).isEqualTo(7);
        assertThat(twoWeeks.path("wins").asLong()).isEqualTo(2);
        assertThat(twoWeeks.path("draws").asLong()).isEqualTo(1);
        assertThat(twoWeeks.path("prizeRank").asInt()).isEqualTo(1);
        assertThat(twoWeeks.path("prizeCoinsAwarded").asLong()).isEqualTo(1000);
        assertThat(twoWeeks.path("prizeExperienceAwarded").asLong()).isEqualTo(500);

        JsonNode current = historyEntry(history, calendar.currentSeasonStart().toString());
        assertThat(current).isNotNull();
        assertThat(current.path("status").asText()).isEqualTo("LIVE");
        assertThat(current.path("points").asLong()).isEqualTo(3);
        assertThat(current.path("wins").asLong()).isEqualTo(1);
        // Not settled yet: no awarded amounts (nulls are omitted from JSON).
        assertThat(current.has("prizeCoinsAwarded")).isFalse();

        // Newest first: the live season precedes the settled one.
        int currentIndex = -1;
        int twoWeeksIndex = -1;
        for (int i = 0; i < history.size(); i++) {
            if (calendar.currentSeasonStart().toString().equals(history.get(i).path("seasonStart").asText())) {
                currentIndex = i;
            }
            if (twoWeeksAgo.toString().equals(history.get(i).path("seasonStart").asText())) {
                twoWeeksIndex = i;
            }
        }
        assertThat(currentIndex).isLessThan(twoWeeksIndex);

        // H3's settled line has no prize tier and no awarded amounts.
        JsonNode h3History = getData(tokenH3, "/api/v1/player/tournaments/mine/history");
        JsonNode h3TwoWeeks = historyEntry(h3History, twoWeeksAgo.toString());
        assertThat(h3TwoWeeks).isNotNull();
        assertThat(h3TwoWeeks.path("status").asText()).isEqualTo("SETTLED");
        assertThat(h3TwoWeeks.path("points").asLong()).isEqualTo(1);
        assertThat(h3TwoWeeks.path("prizeRank").asInt()).isZero();
        assertThat(h3TwoWeeks.has("prizeCoinsAwarded")).isFalse();
    }

    @Test
    @DisplayName("a player who has never played a decided duel has empty history")
    void emptyHistoryForNewPlayer() throws Exception {
        String token = signInNewPlayer("hist_idle", "hist_idle@example.com");

        JsonNode history = getData(token, "/api/v1/player/tournaments/mine/history");

        assertThat(history.size()).isZero();
    }

    @Test
    @DisplayName("a dominant season win (double the runner-up) grants the Season MVP title")
    void seasonMvpTitle() throws Exception {
        String tokenA = signInNewPlayer("mvp_a", "mvp_a@example.com");
        String tokenB = signInNewPlayer("mvp_b", "mvp_b@example.com");
        signInNewPlayer("mvp_c", "mvp_c@example.com");
        UUID a = userIdOf("mvp_a@example.com");
        UUID b = userIdOf("mvp_b@example.com");
        UUID c = userIdOf("mvp_c@example.com");

        String tokenX = signInNewPlayer("mvp_x", "mvp_x@example.com");
        signInNewPlayer("mvp_y", "mvp_y@example.com");
        signInNewPlayer("mvp_z", "mvp_z@example.com");
        UUID x = userIdOf("mvp_x@example.com");
        UUID y = userIdOf("mvp_y@example.com");
        UUID z = userIdOf("mvp_z@example.com");

        // Four weeks ago: A sweeps B (9 pts) while B's only win is over C (3 pts).
        // (Four/five weeks back, not two or three: the history and rival
        // tests own those seasons' settlements and standings.)
        LocalDate fourWeeksAgo = calendar.currentSeasonStart().minusWeeks(4);
        Instant tuesday = calendar.startOfSeason(fourWeeksAgo).plus(Duration.ofDays(1));
        recordWins(a, b, 3, tuesday);
        recordWins(b, c, 1, tuesday.plus(Duration.ofHours(2)));

        // Five weeks ago: X wins the season 10 pts to Y's 7 - champion, not MVP.
        LocalDate fiveWeeksAgo = calendar.currentSeasonStart().minusWeeks(5);
        Instant pastTuesday = calendar.startOfSeason(fiveWeeksAgo).plus(Duration.ofDays(1));
        recordWins(x, y, 3, pastTuesday);
        recordDecidedDuel(x, y, null, pastTuesday.plus(Duration.ofHours(2)));
        recordWins(y, z, 2, pastTuesday.plus(Duration.ofHours(3)));
        flushDuels();

        // Settling both seasons (the read settles every ended duel season).
        season(tokenA, fourWeeksAgo);
        season(tokenX, fiveWeeksAgo);

        JsonNode flairA = getData(tokenA, "/api/v1/player/flair");
        assertThat(ownsTitle(flairA, "SEASON_MVP")).isTrue();
        assertThat(ownsTitle(flairA, "CIRCUIT_CHAMPION")).isTrue();

        JsonNode flairB = getData(tokenB, "/api/v1/player/flair");
        assertThat(ownsTitle(flairB, "SEASON_MVP")).isFalse();
        assertThat(ownsTitle(flairB, "PODIUM_FINISH")).isTrue();

        JsonNode flairX = getData(tokenX, "/api/v1/player/flair");
        assertThat(ownsTitle(flairX, "CIRCUIT_CHAMPION")).isTrue();
        assertThat(ownsTitle(flairX, "SEASON_MVP")).isFalse();
    }

    @Test
    @DisplayName("a player who has not played this season has no standing, not an invented rank")
    void unrankedPlayerHasNoSelfRow() throws Exception {
        String token = signInNewPlayer("tourn_idle", "tourn_idle@example.com");

        JsonNode season = currentSeason(token);

        assertThat(season.path("status").asText()).isEqualTo("LIVE");
        // Nulls are omitted from the JSON, so an unranked caller has no self key at all.
        assertThat(season.path("self").isNull() || season.path("self").isMissingNode()).isTrue();
    }

    @Test
    @DisplayName("seasons must start on a Monday and cannot be in the future")
    void invalidSeasonsRejected() throws Exception {
        String token = signInNewPlayer("tourn_valid", "tourn_valid@example.com");

        LocalDate wednesday = calendar.currentSeasonStart().plusDays(2);
        mockMvc.perform(authGet("/api/v1/player/tournaments/" + wednesday, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tournament seasons start on a Monday"));

        LocalDate futureMonday = calendar.currentSeasonStart().plusWeeks(1);
        mockMvc.perform(authGet("/api/v1/player/tournaments/" + futureMonday, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("That tournament season has not started yet"));
    }
}
