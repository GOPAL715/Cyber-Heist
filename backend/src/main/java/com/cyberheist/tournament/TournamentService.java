package com.cyberheist.tournament;

import com.cyberheist.activity.ActivityService;
import com.cyberheist.activity.ActivityType;
import com.cyberheist.game.BusinessCalendar;
import com.cyberheist.game.MilestoneRewardService;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.player.PlayerProfileRepository;
import com.cyberheist.player.PlayerTitle;
import com.cyberheist.reward.Reward;
import com.cyberheist.tournament.dto.TournamentHistoryEntryResponse;
import com.cyberheist.tournament.dto.TournamentSeasonResponse;
import com.cyberheist.user.UserRepository;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Weekly duel-circuit tournaments (Phase 18).
 *
 * <h2>Seasons and scoring</h2>
 * A season is one business week, Monday to Monday in the business timezone
 * ({@link BusinessCalendar} decides the boundary, like every other
 * business date). Standings are derived live from the duels table: a
 * decided duel (COMPLETED or EXPIRED with a recorded outcome) credits its
 * participants in the season its outcome was recorded. Win = 3 points,
 * draw = 1, loss = 0. Ranking is points, then wins, then fewer losses,
 * then username - ordinal ranks in SQL, the same shape the lifetime
 * leaderboards use. There is no stored score to drift from the duels
 * actually played.
 *
 * <h2>Settlement</h2>
 * Nothing runs on a timer. The first tournament read after a season ends
 * settles it (and any earlier season with decided duels that is still
 * open): under a transaction-scoped advisory lock it pays the first three
 * players with at least one win their {@link TournamentPrize}, through
 * the ordinary milestone reward path so bonuses apply as everywhere else,
 * records the amounts actually credited, and writes the settlement row
 * that makes the season final. The unique constraints on both tables are
 * the backstop: a season can settle - and a prize can pay - only once,
 * however many reads race to close it.
 */
@Service
public class TournamentService {

    private static final Logger log = LoggerFactory.getLogger(TournamentService.class);

    private static final int PAGE_SIZE = 50;
    private static final int WIN_POINTS = 3;
    private static final int DRAW_POINTS = 1;
    /** A year of seasons is more history than a profile strip needs to carry. */
    private static final int HISTORY_LIMIT = 52;

    /** Minimum points for a dominant season win to count as MVP (three wins). */
    private static final long MVP_MIN_POINTS = 9;

    private final JdbcTemplate jdbc;
    private final BusinessCalendar calendar;
    private final TournamentSettlementRepository settlements;
    private final TournamentPrizeAwardRepository awards;
    private final PlayerProfileRepository profiles;
    private final UserRepository users;
    private final MilestoneRewardService milestoneRewards;
    private final ActivityService activity;
    private final boolean postgres;

    public TournamentService(JdbcTemplate jdbc,
                             BusinessCalendar calendar,
                             TournamentSettlementRepository settlements,
                             TournamentPrizeAwardRepository awards,
                             PlayerProfileRepository profiles,
                             UserRepository users,
                             MilestoneRewardService milestoneRewards,
                             ActivityService activity) {
        this.jdbc = jdbc;
        this.calendar = calendar;
        this.settlements = settlements;
        this.awards = awards;
        this.profiles = profiles;
        this.users = users;
        this.milestoneRewards = milestoneRewards;
        this.activity = activity;
        this.postgres = detectPostgres(jdbc);
    }

    // ------------------------------------------------------------------ reads

    /** The live season, settling any season that ended before it. */
    @Transactional
    public TournamentSeasonResponse currentSeason(UUID callerId) {
        settleEndedSeasons();
        return build(calendar.currentSeasonStart(), callerId);
    }

    /**
     * One named season by its Monday. A past season is settled on the way
     * (if it has not been already), so what is shown for it is final.
     *
     * @throws TournamentException the date is not a Monday, or is in the future
     */
    @Transactional
    public TournamentSeasonResponse season(LocalDate seasonStart, UUID callerId) {
        if (seasonStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw TournamentException.seasonMustStartOnMonday();
        }
        LocalDate currentStart = calendar.currentSeasonStart();
        if (seasonStart.isAfter(currentStart)) {
            throw TournamentException.seasonNotStarted();
        }
        settleEndedSeasons();
        if (seasonStart.isBefore(currentStart) && !settlements.existsBySeasonStart(seasonStart)) {
            settleSeason(seasonStart);
        }
        return build(seasonStart, callerId);
    }

    /**
     * The caller's tournament history (Phase 22), newest season first:
     * every season they played a decided duel in, plus any season an award
     * row says they were paid in. Ended seasons settle on the way in, as
     * everywhere else, so a finished season's line carries the amounts
     * actually credited. Capped at the most recent {@value #HISTORY_LIMIT}
     * seasons - a year of Mondays.
     */
    @Transactional
    public List<TournamentHistoryEntryResponse> history(UUID callerId) {
        settleEndedSeasons();

        java.util.TreeSet<LocalDate> seasons = playedSeasons(callerId);
        Map<LocalDate, TournamentPrizeAward> awardBySeason = new HashMap<>();
        for (TournamentPrizeAward award : awards.findByUserIdOrderBySeasonStartDesc(callerId)) {
            seasons.add(award.getSeasonStart());
            awardBySeason.put(award.getSeasonStart(), award);
        }

        LocalDate currentStart = calendar.currentSeasonStart();
        List<TournamentHistoryEntryResponse> entries = new ArrayList<>();
        for (LocalDate seasonStart : seasons.descendingSet()) {
            if (entries.size() >= HISTORY_LIMIT) {
                break;
            }
            List<RawStanding> ranked = computeStandings(seasonStart);
            var self = ranked.stream()
                    .filter(standing -> standing.userId().equals(callerId))
                    .findFirst()
                    .orElse(null);
            if (self == null) {
                continue;
            }
            TournamentPrizeAward award = awardBySeason.get(seasonStart);
            String status = settlements.existsBySeasonStart(seasonStart) ? "SETTLED"
                    : seasonStart.equals(currentStart) ? "LIVE" : "PENDING_SETTLEMENT";
            entries.add(new TournamentHistoryEntryResponse(
                    seasonStart,
                    seasonStart.plusWeeks(1),
                    status,
                    self.rank(),
                    self.points(),
                    self.wins(),
                    self.losses(),
                    self.draws(),
                    self.played(),
                    prizeRanksOf(ranked).getOrDefault(callerId, 0),
                    award == null ? null : award.getXpAwarded(),
                    award == null ? null : award.getCoinsAwarded()));
        }
        return entries;
    }

    /** Distinct seasons in which the caller has a decided duel, oldest first. */
    private java.util.TreeSet<LocalDate> playedSeasons(UUID callerId) {
        String sql = """
                SELECT COALESCE(d.completed_at, d.activated_at, d.created_at) AS decided_at
                FROM duels d
                WHERE d.status IN ('COMPLETED', 'EXPIRED')
                  AND (d.challenger_id = ? OR d.opponent_id = ?)
                """;
        java.util.TreeSet<LocalDate> seasons = new java.util.TreeSet<>();
        for (Map<String, Object> row : jdbc.queryForList(sql, callerId, callerId)) {
            var decidedAt = toInstant(lowerCasedKeys(row).get("decided_at"));
            if (decidedAt != null) {
                seasons.add(calendar.seasonStartOf(
                        java.time.LocalDate.ofInstant(decidedAt, calendar.zone())));
            }
        }
        return seasons;
    }

    // ------------------------------------------------------------- settlement

    /**
     * Settles every ended season that holds decided duels and is still open.
     * Runs inside the caller's transaction; the advisory lock serialises
     * concurrent closers so the standings snapshot and the payouts agree.
     */
    private void settleEndedSeasons() {
        acquireSettlementLock();
        LocalDate currentStart = calendar.currentSeasonStart();
        // Distinct ended seasons holding decided duels, bucketed by the
        // business calendar (the one place a season boundary is decided).
        // Done in Java rather than SQL date_trunc so the same code runs on
        // every database the suite uses.
        String sql = """
                SELECT COALESCE(d.completed_at, d.activated_at, d.created_at) AS decided_at
                FROM duels d
                WHERE d.status IN ('COMPLETED', 'EXPIRED')
                  AND COALESCE(d.completed_at, d.activated_at, d.created_at) < ?
                """;
        java.util.TreeSet<LocalDate> endedSeasons = new java.util.TreeSet<>();
        for (Map<String, Object> row : jdbc.queryForList(sql,
                Timestamp.from(calendar.startOfSeason(currentStart)))) {
            var decidedAt = toInstant(lowerCasedKeys(row).get("decided_at"));
            if (decidedAt != null) {
                endedSeasons.add(calendar.seasonStartOf(
                        java.time.LocalDate.ofInstant(decidedAt, calendar.zone())));
            }
        }
        for (LocalDate seasonStart : endedSeasons) {
            if (!settlements.existsBySeasonStart(seasonStart)) {
                settleSeason(seasonStart);
            }
        }
    }

    /**
     * Pays one season's top three and marks it settled, atomically. The
     * prize winners are the first three players in the standings holding
     * at least one win - a week of draws alone pays nobody, because the
     * circuit rewards winning duels.
     */
    private void settleSeason(LocalDate seasonStart) {
        if (settlements.existsBySeasonStart(seasonStart)) {
            return;
        }
        var settledAt = calendar.now();
        settlements.save(new TournamentSettlement(UUID.randomUUID(), seasonStart, settledAt));

        int prizeRank = 0;
        for (RawStanding standing : computeStandings(seasonStart)) {
            if (standing.wins() <= 0) {
                continue;
            }
            prizeRank++;
            if (prizeRank > 3) {
                break;
            }
            TournamentPrize prize = TournamentPrize.forRank(prizeRank).orElseThrow();
            var profile = profiles.findByUserIdForUpdate(standing.userId());
            if (profile.isEmpty()) {
                log.warn("Tournament {} prize #{} skipped: no profile for user {}",
                        seasonStart, prizeRank, standing.userId());
                continue;
            }
            PlayerProfile winner = profile.get();
            MilestoneRewardService.Payout payout = milestoneRewards.pay(
                    winner, new Reward(prize.experience(), prize.coins()));
            profiles.save(winner);
            awards.save(new TournamentPrizeAward(
                    UUID.randomUUID(), seasonStart, standing.userId(), prizeRank,
                    (int) standing.points(), (int) standing.wins(),
                    payout.experience(), payout.coins(), settledAt));
            activity.record(standing.userId(), ActivityType.TOURNAMENT_PRIZE,
                    "Finished #" + prizeRank + " in the weekly tournament (week of " + seasonStart
                            + "): +" + payout.coins() + " coins, +" + payout.experience() + " XP");
            // Deliberately no milestone evaluation here: the prize lands in
            // lifetime totals (so level/coins achievements catch up on the
            // winner's next read, like every derived stat), but it is not
            // gameplay performed today, so it earns no daily counters.
            log.info("Tournament {} settled prize #{} -> {} (+{} xp, +{} coins)",
                    seasonStart, prizeRank, standing.userId(), payout.experience(), payout.coins());
        }
        log.info("Tournament season {} settled ({} prizes)", seasonStart, prizeRank);
    }

    private void acquireSettlementLock() {
        if (!postgres) {
            return;
        }
        jdbc.queryForList("SELECT pg_advisory_xact_lock(hashtext('tournament-settlement'))");
    }

    // --------------------------------------------------------------- standings

    /** Every player with a decided duel in the window, in rank order. */
    private List<RawStanding> computeStandings(LocalDate seasonStart) {
        String sql = """
                WITH decided AS (
                    SELECT challenger_id, opponent_id, winner_id
                    FROM duels
                    WHERE status IN ('COMPLETED', 'EXPIRED')
                      AND COALESCE(completed_at, activated_at, created_at) >= ?
                      AND COALESCE(completed_at, activated_at, created_at) < ?
                ), participant AS (
                    SELECT challenger_id AS user_id, winner_id FROM decided
                    UNION ALL
                    SELECT opponent_id AS user_id, winner_id FROM decided
                ), agg AS (
                    SELECT user_id,
                           COUNT(*) AS played,
                           SUM(CASE WHEN winner_id = user_id THEN 1 ELSE 0 END) AS wins,
                           SUM(CASE WHEN winner_id IS NOT NULL AND winner_id <> user_id THEN 1 ELSE 0 END) AS losses,
                           SUM(CASE WHEN winner_id IS NULL THEN 1 ELSE 0 END) AS draws
                    FROM participant
                    GROUP BY user_id
                ), ranked AS (
                    SELECT a.user_id AS user_id,
                           u.username AS username,
                           p.level AS level,
                           p.title_code AS title_code,
                           p.avatar_emoji AS avatar_emoji,
                           a.played AS played,
                           a.wins AS wins,
                           a.losses AS losses,
                           a.draws AS draws,
                           (a.wins * %d + a.draws * %d) AS points,
                           ROW_NUMBER() OVER (
                               ORDER BY (a.wins * %d + a.draws * %d) DESC,
                                        a.wins DESC, a.losses ASC, u.username ASC
                           ) AS rnk
                    FROM agg a
                    JOIN users u ON u.id = a.user_id
                    JOIN player_profiles p ON p.user_id = a.user_id
                )
                SELECT * FROM ranked ORDER BY rnk
                """.formatted(WIN_POINTS, DRAW_POINTS, WIN_POINTS, DRAW_POINTS);

        List<RawStanding> standings = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList(sql,
                Timestamp.from(calendar.startOfSeason(seasonStart)),
                Timestamp.from(calendar.startOfNextSeason(seasonStart)))) {
            Map<String, Object> columns = lowerCasedKeys(row);
            standings.add(new RawStanding(
                    number(columns.get("rnk")).longValue(),
                    uuid(columns.get("user_id")),
                    String.valueOf(columns.get("username")),
                    number(columns.get("level")).intValue(),
                    number(columns.get("points")).longValue(),
                    number(columns.get("wins")).longValue(),
                    number(columns.get("losses")).longValue(),
                    number(columns.get("draws")).longValue(),
                    number(columns.get("played")).longValue(),
                    stringOrNull(columns.get("title_code")),
                    stringOrNull(columns.get("avatar_emoji"))));
        }
        return standings;
    }

    /**
     * Prize tiers follow the same rule settlement pays by: the first three
     * win-holders in the standings. Everyone else is absent (prizeRank 0).
     */
    private Map<UUID, Integer> prizeRanksOf(List<RawStanding> ranked) {
        Map<UUID, Integer> prizeRankByUser = new HashMap<>();
        int nextPrizeRank = 1;
        for (RawStanding standing : ranked) {
            if (standing.wins() > 0 && nextPrizeRank <= 3) {
                prizeRankByUser.put(standing.userId(), nextPrizeRank++);
            }
        }
        return prizeRankByUser;
    }

    /**
     * Whether this player has ever won a settled season dominantly enough
     * to be its MVP (Phase 36): rank 1 with at least {@value #MVP_MIN_POINTS}
     * points and at least double the runner-up's points. The floor stops a
     * single-meeting season from minting one; the doubled runner-up stops
     * a photo-finish from counting as dominance. Derived from the settled
     * award rows plus the same standings the season board shows.
     */
    @Transactional(readOnly = true)
    public boolean hasMvpSeason(UUID userId) {
        for (TournamentPrizeAward award : awards.findByUserIdOrderBySeasonStartDesc(userId)) {
            if (award.getPrizeRank() != 1) {
                continue;
            }
            List<RawStanding> ranked = computeStandings(award.getSeasonStart());
            if (ranked.size() >= 2 && ranked.get(0).userId().equals(userId)) {
                long top = ranked.get(0).points();
                long runnerUp = ranked.get(1).points();
                if (top >= MVP_MIN_POINTS && runnerUp > 0 && top >= 2 * runnerUp) {
                    return true;
                }
            }
        }
        return false;
    }

    private TournamentSeasonResponse build(LocalDate seasonStart, UUID callerId) {
        List<RawStanding> ranked = computeStandings(seasonStart);

        Map<UUID, Integer> prizeRankByUser = prizeRanksOf(ranked);

        List<TournamentSeasonResponse.Entry> entries = new ArrayList<>();
        TournamentSeasonResponse.Entry self = null;
        for (RawStanding standing : ranked) {
            int prizeRank = prizeRankByUser.getOrDefault(standing.userId(), 0);
            var prize = TournamentPrize.forRank(prizeRank);
            TournamentSeasonResponse.Entry entry = new TournamentSeasonResponse.Entry(
                    standing.rank(),
                    standing.userId(),
                    standing.username(),
                    standing.level(),
                    standing.points(),
                    standing.wins(),
                    standing.losses(),
                    standing.draws(),
                    standing.played(),
                    prizeRank,
                    prize.map(TournamentPrize::experience).orElse(0L),
                    prize.map(TournamentPrize::coins).orElse(0L),
                    PlayerTitle.displayNameOf(standing.titleCode()),
                    standing.avatarEmoji());
            if (standing.rank() <= PAGE_SIZE) {
                entries.add(entry);
            }
            if (standing.userId().equals(callerId)) {
                self = entry;
            }
        }

        boolean settled = settlements.existsBySeasonStart(seasonStart);
        List<TournamentSeasonResponse.Award> awardViews = new ArrayList<>();
        if (settled) {
            for (TournamentPrizeAward award : awards.findBySeasonStartOrderByPrizeRankAsc(seasonStart)) {
                String username = users.findById(award.getUserId())
                        .map(user -> user.getUsername())
                        .orElse("unknown");
                awardViews.add(new TournamentSeasonResponse.Award(
                        award.getPrizeRank(), award.getUserId(), username,
                        award.getPoints(), award.getWins(),
                        award.getXpAwarded(), award.getCoinsAwarded()));
            }
        }

        String status = settled ? "SETTLED"
                : seasonStart.equals(calendar.currentSeasonStart()) ? "LIVE" : "PENDING_SETTLEMENT";
        List<TournamentSeasonResponse.Prize> prizeCatalogue = Arrays.stream(TournamentPrize.values())
                .map(prize -> new TournamentSeasonResponse.Prize(prize.rank(), prize.experience(), prize.coins()))
                .toList();

        return new TournamentSeasonResponse(
                seasonStart,
                seasonStart.plusWeeks(1),
                status,
                entries,
                self,
                ranked.size(),
                prizeCatalogue,
                awardViews);
    }

    private record RawStanding(
            long rank,
            UUID userId,
            String username,
            int level,
            long points,
            long wins,
            long losses,
            long draws,
            long played,
            String titleCode,
            String avatarEmoji
    ) {
    }

    // ------------------------------------------------------------------ helpers

    private static boolean detectPostgres(JdbcTemplate jdbc) {
        try {
            DataSource dataSource = jdbc.getDataSource();
            if (dataSource == null) {
                return false;
            }
            try (Connection connection = dataSource.getConnection()) {
                String product = connection.getMetaData().getDatabaseProductName();
                return product != null && product.toLowerCase(Locale.ROOT).contains("postgres");
            }
        } catch (RuntimeException | java.sql.SQLException ex) {
            log.debug("Could not detect database product for tournament lock: {}", ex.toString());
            return false;
        }
    }

    private static Map<String, Object> lowerCasedKeys(Map<String, Object> row) {
        Map<String, Object> lowered = new LinkedHashMap<>();
        row.forEach((key, value) -> lowered.put(key.toLowerCase(Locale.ROOT), value));
        return lowered;
    }

    private static java.time.Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.Instant instant) {
            return instant;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof java.time.OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        return java.time.Instant.parse(String.valueOf(value));
    }

    private static String stringOrNull(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Number number(Object value) {
        return value instanceof Number number ? number : Long.valueOf(String.valueOf(value));
    }

    private static UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(String.valueOf(value));
    }
}
