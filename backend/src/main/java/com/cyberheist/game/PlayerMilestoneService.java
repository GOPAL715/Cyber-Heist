package com.cyberheist.game;

import com.cyberheist.activity.ActivityService;
import com.cyberheist.activity.ActivityType;
import com.cyberheist.achievement.AchievementService;
import com.cyberheist.daily.DailyChallengeService;
import com.cyberheist.daily.DailyMetric;
import com.cyberheist.daily.StreakService;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.player.PlayerProfileRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single door between Phase 1-6 and Phase 7.
 *
 * <p>Every existing service that performs a meaningful action calls into this class
 * and nothing else. None of them knows that achievements or daily challenges exist:
 * a mission completion reports that it happened, and this class decides what that
 * means for milestones. That is the whole integration surface - four call sites in
 * four services - and it is why adding a new milestone type later does not mean
 * editing a mission, a boss, a purchase and a skill unlock.
 *
 * <h2>Ordering, and why it is fixed</h2>
 * <ol>
 *   <li><b>Daily counters first.</b> They are the raw facts. An achievement that
 *       counts something, and a daily objective that counts the same thing, must both
 *       see the event before either is evaluated.</li>
 *   <li><b>Streak.</b> Cheap, and it may pay a milestone that raises the level.</li>
 *   <li><b>Daily evaluation.</b> May complete objectives and pay.</li>
 *   <li><b>Achievements last.</b> Achievements read derived state, including the
 *       level and lifetime coins the two steps above may just have changed.</li>
 * </ol>
 *
 * <p>Doing it in this order means one evaluation sees the fully updated player, so a
 * mission that levels the player up can unlock {@code RISING_HACKER} on the same
 * request instead of the next one.
 *
 * <h2>Transactions</h2>
 * Every method here runs in the caller's transaction, or opens one when called from a
 * read. Two consequences worth naming: an unlock and its reward always commit
 * together with the event that caused it, and a failure anywhere rolls all of it
 * back together rather than leaving an achievement marked earned with no payout.
 */
@Service
public class PlayerMilestoneService {

    private static final Logger log = LoggerFactory.getLogger(PlayerMilestoneService.class);

    /**
     * How many times one event may trigger a fresh achievement pass.
     *
     * <p>Paying an achievement grants XP, which can cross a level boundary, which can
     * satisfy {@code RISING_HACKER}, which pays XP again. One pass would leave that
     * achievement for the player's next action, so a mission that levels them up would
     * not credit the level milestone until they did something else.
     *
     * <p>Each further pass has to unlock something genuinely new to continue, so this
     * terminates on its own. The bound is a backstop for a pathological catalogue: it
     * degrades to "the rest arrive next time" rather than looping.
     */
    private static final int MAX_ACHIEVEMENT_PASSES = 3;

    private final AchievementService achievements;
    private final DailyChallengeService dailyChallenges;
    private final StreakService streaks;
    private final ActivityService activity;
    private final PlayerProfileRepository profiles;

    public PlayerMilestoneService(AchievementService achievements,
                                  DailyChallengeService dailyChallenges,
                                  StreakService streaks,
                                  ActivityService activity,
                                  PlayerProfileRepository profiles) {
        this.achievements = achievements;
        this.dailyChallenges = dailyChallenges;
        this.streaks = streaks;
        this.activity = activity;
        this.profiles = profiles;
    }

    /**
     * A mission was solved.
     *
     * <p>Counts as one mission and one puzzle, and carries the actual payout into the
     * XP and coin daily totals - the real amounts, not the mission's catalogue
     * figures, so a bonus-inflated reward is credited as what it was worth.
     *
     * @param earnedXp   the final XP the mission paid, after bonuses
     * @param earnedCoins the final coins the mission paid
     */
    public List<MilestoneUnlock> missionSolved(UUID userId, PlayerProfile profile,
                                               long earnedXp, long earnedCoins) {
        dailyChallenges.recordEvent(userId, DailyMetric.MISSIONS_COMPLETED, 1);
        countPuzzleSolved(userId);
        dailyChallenges.recordEvent(userId, DailyMetric.XP_EARNED, earnedXp);
        dailyChallenges.recordEvent(userId, DailyMetric.COINS_EARNED, earnedCoins);
        return evaluateAll(userId, profile, "mission solved");
    }

    /**
     * A prestige mission rerun was solved (Phase 31).
     *
     * <p>Counts as one solved puzzle and carries the actual (scaled)
     * payout into today's XP/coin totals, then evaluates as usual - but
     * deliberately does <strong>not</strong> record a mission completion:
     * the mission was already completed once for the daily counter, and
     * letting reruns farm the completion objective on a single mission
     * would make it a treadmill rather than a goal. The puzzle was
     * genuinely solved, so the puzzle count stands.
     *
     * @param earnedXp    the final XP the prestige run paid, after bonuses
     * @param earnedCoins the final coins the prestige run paid
     */
    public List<MilestoneUnlock> missionPrestigeSolved(UUID userId, PlayerProfile profile,
                                                       long earnedXp, long earnedCoins) {
        countPuzzleSolved(userId);
        dailyChallenges.recordEvent(userId, DailyMetric.XP_EARNED, earnedXp);
        dailyChallenges.recordEvent(userId, DailyMetric.COINS_EARNED, earnedCoins);
        return evaluateAll(userId, profile, "prestige mission solved");
    }

    /**
     * A puzzle was solved inside a boss stage.
     *
     * <p>Counts as one puzzle against today's total, and does nothing else.
     *
     * <p>The narrow contract is the point, not an accident. A boss stage is one
     * step of a fight that is still running and may still be lost, so the
     * milestone evaluation a mission completion performs - unlocking
     * achievements, completing daily objectives, paying their rewards - would
     * land in the middle of that fight if it ran here. The XP such a payout
     * carries would cross a level boundary before the boss's own reward does,
     * which would move the level-up out of the victory response that describes
     * it and would change what a boss victory is worth. The approved change is
     * the daily puzzle total, so that is all this records.
     *
     * <p>The objective still completes. A daily objective is measured against
     * the counters, not against the moment they moved, so the evaluation a boss
     * victory already performs reads these totals and pays whatever they have
     * made due.
     */
    public void bossStageSolved(UUID userId) {
        countPuzzleSolved(userId);
    }

    /**
     * The one place a solved puzzle is counted.
     *
     * <p>Both paths - a mission's puzzle and a boss stage's puzzle - go through
     * here, so "one solved puzzle is one puzzle today" has a single definition
     * instead of two that have to be kept in step.
     */
    private void countPuzzleSolved(UUID userId) {
        dailyChallenges.recordEvent(userId, DailyMetric.PUZZLES_SOLVED, 1);
    }

    /** A boss was defeated. */
    public List<MilestoneUnlock> bossDefeated(UUID userId, PlayerProfile profile,
                                              long earnedXp, long earnedCoins, String bossName) {
        dailyChallenges.recordEvent(userId, DailyMetric.BOSSES_DEFEATED, 1);
        dailyChallenges.recordEvent(userId, DailyMetric.XP_EARNED, earnedXp);
        dailyChallenges.recordEvent(userId, DailyMetric.COINS_EARNED, earnedCoins);
        activity.record(userId, ActivityType.BOSS_VICTORY, "Defeated " + bossName);
        return evaluateAll(userId, profile, "boss defeated");
    }

    /** An item was bought. */
    public List<MilestoneUnlock> itemPurchased(UUID userId, PlayerProfile profile) {
        return evaluateAll(userId, profile, "item purchased");
    }

    /** A skill was upgraded. */
    public List<MilestoneUnlock> skillUpgraded(UUID userId, PlayerProfile profile) {
        return evaluateAll(userId, profile, "skill upgraded");
    }

    /** Equipment changed. */
    public List<MilestoneUnlock> equipmentChanged(UUID userId, PlayerProfile profile) {
        return evaluateAll(userId, profile, "equipment changed");
    }

    /**
     * A consumable was used.
     *
     * <p>The lifetime count itself lives on the profile and is incremented by
     * the caller in the same transaction; this records the daily counter and
     * then evaluates, so a use can complete a daily objective and is measured
     * by the consumable achievements like any other derived stat.
     */
    public List<MilestoneUnlock> consumableUsed(UUID userId, PlayerProfile profile) {
        dailyChallenges.recordEvent(userId, DailyMetric.CONSUMABLES_USED, 1);
        return evaluateAll(userId, profile, "consumable used");
    }

    /**
     * A duel was won.
     *
     * <p>Counts the win and carries the actual payout into today's XP/coin
     * totals, like a boss victory does; the lifetime win itself is counted
     * by the achievements from the duels table. Losses record nothing — a
     * duel loss is not progress toward anything.
     */
    public List<MilestoneUnlock> duelWon(UUID userId, PlayerProfile profile,
                                         long earnedXp, long earnedCoins) {
        dailyChallenges.recordEvent(userId, DailyMetric.DUELS_WON, 1);
        dailyChallenges.recordEvent(userId, DailyMetric.XP_EARNED, earnedXp);
        dailyChallenges.recordEvent(userId, DailyMetric.COINS_EARNED, earnedCoins);
        return evaluateAll(userId, profile, "duel won");
    }

    /**
     * Catches up on anything that was due, with no new event.
     *
     * <p>This is what a player reading their achievements or opening the daily page
     * triggers. Because progress is derived from real state, evaluating without an
     * event is not a shortcut around the rules - it is the same computation the
     * event path runs, and it pays exactly what it would have paid then.
     */
    @Transactional
    public List<MilestoneUnlock> evaluateOnly(UUID userId, PlayerProfile profile) {
        return evaluateAll(userId, profile, "read");
    }

    private List<MilestoneUnlock> evaluateAll(UUID userId, PlayerProfile profile, String cause) {
        // Serialize evaluation per player with the profile lock FIRST - the
        // application's one lock order. The streak/daily/achievement services
        // each take this lock when their caller does not already hold it, but
        // without taking it here, before any of them touches their own rows,
        // two concurrent evaluations could lock streak/daily rows in opposite
        // orders and deadlock into a 500 instead of one clean 409. Callers
        // that already hold the lock (missions, bosses, purchases...) re-lock
        // the same row in the same transaction, which is a no-op.
        profiles.findByUserIdForUpdate(userId);

        List<MilestoneUnlock> unlocked = new ArrayList<>();

        unlocked.addAll(streaks.recordActivity(userId, profile));
        unlocked.addAll(dailyChallenges.evaluate(userId, profile));

        // Repeat while achievements keep unlocking, so XP paid by one milestone can
        // satisfy a level milestone in the same request. Each pass must find something
        // new to justify another, and the bound stops a pathological catalogue from
        // spinning.
        for (int pass = 0; pass < MAX_ACHIEVEMENT_PASSES; pass++) {
            List<MilestoneUnlock> earned = achievements.evaluate(userId, profile);
            if (earned.isEmpty()) {
                break;
            }
            unlocked.addAll(earned);
        }

        if (!unlocked.isEmpty()) {
            log.debug("Player {} unlocked {} milestone(s) after {}", userId, unlocked.size(), cause);
        }

        // Phase 11 feed: achievement unlocks are the feed-worthy subset (daily
        // and streak unlocks stay out — the feed is friends' headline
        // moments, not a payout ledger). Recorded here, inside the caller's
        // transaction, so an unlock and its feed entry commit together.
        for (MilestoneUnlock unlock : unlocked) {
            if (unlock.kind() == MilestoneKind.ACHIEVEMENT) {
                activity.record(userId, ActivityType.ACHIEVEMENT_UNLOCKED, unlock.name());
            }
        }
        return unlocked;
    }
}
