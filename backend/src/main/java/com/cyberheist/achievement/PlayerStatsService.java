package com.cyberheist.achievement;

import com.cyberheist.boss.BossEncounterRepository;
import com.cyberheist.boss.EncounterStatus;
import com.cyberheist.duel.DuelRepository;
import com.cyberheist.duel.DuelStatus;
import com.cyberheist.daily.DailyChallengeProgressRepository;
import com.cyberheist.daily.PlayerStreak;
import com.cyberheist.daily.PlayerStreakRepository;
import com.cyberheist.game.GameProperties;
import com.cyberheist.mission.MissionProgressRepository;
import com.cyberheist.mission.MissionStatus;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import com.cyberheist.puzzle.PuzzleType;
import com.cyberheist.shop.PlayerEquipmentRepository;
import com.cyberheist.shop.PlayerInventoryRepository;
import com.cyberheist.skill.PlayerSkillRepository;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measures a player against the milestone catalogue.
 *
 * <p>Every number this produces is read from a table that already records real
 * play. Nothing is tallied here and nothing is stored between requests, so the
 * central property of the achievement system falls out for free: a replayed
 * submission or a second concurrent completion re-reads the same facts and reaches
 * the same conclusion, instead of adding a delta a second time.
 *
 * <p>Two consequences worth stating, because they are why this is derived rather
 * than accumulated:
 * <ul>
 *   <li>a player who already satisfies a milestone before this feature exists is
 *       credited the first time their state is evaluated, rather than being locked
 *       out of it forever;</li>
 *   <li>a milestone can never be inflated by replaying the request that earned it.</li>
 * </ul>
 *
 * <p>Only the requirement types an active achievement actually uses are measured,
 * so the query count follows the catalogue rather than the enum.
 */
@Service
public class PlayerStatsService {

    private final MissionProgressRepository missions;
    private final PuzzleAttemptRepository puzzles;
    private final PlayerInventoryRepository inventory;
    private final PlayerEquipmentRepository equipment;
    private final PlayerSkillRepository skills;
    private final BossEncounterRepository encounters;
    private final DailyChallengeProgressRepository dailyProgress;
    private final PlayerStreakRepository streaks;
    private final DuelRepository duels;
    private final GameProperties properties;

    public PlayerStatsService(MissionProgressRepository missions,
                              PuzzleAttemptRepository puzzles,
                              PlayerInventoryRepository inventory,
                              PlayerEquipmentRepository equipment,
                              PlayerSkillRepository skills,
                              BossEncounterRepository encounters,
                              DailyChallengeProgressRepository dailyProgress,
                              PlayerStreakRepository streaks,
                              DuelRepository duels,
                              GameProperties properties) {
        this.missions = missions;
        this.puzzles = puzzles;
        this.inventory = inventory;
        this.equipment = equipment;
        this.skills = skills;
        this.encounters = encounters;
        this.dailyProgress = dailyProgress;
        this.streaks = streaks;
        this.duels = duels;
        this.properties = properties;
    }

    /**
     * Measures exactly the requirements asked for.
     *
     * @param userId  whose state to read
     * @param needed  the requirement types the caller will consult; anything else is
     *                left unmeasured and reads as zero
     * @param profile the caller's profile, so level and lifetime coins are read from
     *                the in-memory instance rather than re-queried
     */
    @Transactional(readOnly = true)
    public PlayerStats measure(UUID userId, Set<AchievementRequirement> needed, PlayerProfile profile) {
        PlayerStats.Builder builder = PlayerStats.builder();

        // Two of these come straight off the profile, so they cost nothing.
        if (needed.contains(AchievementRequirement.PLAYER_LEVEL)) {
            builder.measure(AchievementRequirement.PLAYER_LEVEL, profile.getLevel());
        }
        if (needed.contains(AchievementRequirement.COINS_EARNED)) {
            builder.measure(AchievementRequirement.COINS_EARNED, profile.getCoinsEarned());
        }
        if (needed.contains(AchievementRequirement.CONSUMABLES_USED)) {
            builder.measure(AchievementRequirement.CONSUMABLES_USED, profile.getConsumablesUsed());
        }

        if (needed.contains(AchievementRequirement.MISSIONS_COMPLETED)) {
            builder.measure(AchievementRequirement.MISSIONS_COMPLETED,
                    missions.countByUserIdAndStatus(userId, MissionStatus.COMPLETED));
        }
        if (needed.contains(AchievementRequirement.PUZZLES_SOLVED)) {
            builder.measure(AchievementRequirement.PUZZLES_SOLVED,
                    puzzles.countSolvedMissionPuzzles(userId));
        }
        if (needed.contains(AchievementRequirement.ALL_FAMILIES_SOLVED)) {
            builder.measure(AchievementRequirement.ALL_FAMILIES_SOLVED,
                    puzzles.countDistinctSolvedMissionFamilies(userId));
        }

        // The five puzzle families are one query each, issued only if a milestone
        // asks for that family.
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.CIPHER_SOLVED, PuzzleType.CIPHER);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.LOGIC_SOLVED, PuzzleType.LOGIC);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.PATTERN_SOLVED, PuzzleType.PATTERN);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.SEQUENCE_SOLVED, PuzzleType.SEQUENCE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.TIMED_SOLVED, PuzzleType.TIMED);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.MEMORY_SOLVED, PuzzleType.MEMORY);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.BINARY_SOLVED, PuzzleType.BINARY);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.COORDS_SOLVED, PuzzleType.COORDS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.GRID_SOLVED, PuzzleType.GRID);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.ROMAN_SOLVED, PuzzleType.ROMAN);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.CLOCK_SOLVED, PuzzleType.CLOCK);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.EQUATION_SOLVED, PuzzleType.EQUATION);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.FRACTION_SOLVED, PuzzleType.FRACTION);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.PRIME_SOLVED, PuzzleType.PRIME);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.PERCENTAGE_SOLVED, PuzzleType.PERCENTAGE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.GCDLCM_SOLVED, PuzzleType.GCDLCM);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.TEMPERATURE_SOLVED, PuzzleType.TEMPERATURE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.LENGTH_SOLVED, PuzzleType.LENGTH);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.WEIGHT_SOLVED, PuzzleType.WEIGHT);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.POWERS_SOLVED, PuzzleType.POWERS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.SPEED_SOLVED, PuzzleType.SPEED);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.COMBINATORICS_SOLVED, PuzzleType.COMBINATORICS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.AREA_SOLVED, PuzzleType.AREA);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.VOLUME_SOLVED, PuzzleType.VOLUME);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.DURATION_SOLVED, PuzzleType.DURATION);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.ROUNDING_SOLVED, PuzzleType.ROUNDING);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.ROOTS_SOLVED, PuzzleType.ROOTS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.LOGARITHMS_SOLVED, PuzzleType.LOGARITHMS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.STATISTICS_SOLVED, PuzzleType.STATISTICS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.FACTORIAL_SOLVED, PuzzleType.FACTORIAL);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.ANGLES_SOLVED, PuzzleType.ANGLES);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.A1Z26_SOLVED, PuzzleType.A1Z26);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.ZONE_SOLVED, PuzzleType.ZONE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.FUNCTIONS_SOLVED, PuzzleType.FUNCTIONS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.DISTANCE_SOLVED, PuzzleType.DISTANCE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.PROBABILITY_SOLVED, PuzzleType.PROBABILITY);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.VIETA_SOLVED, PuzzleType.VIETA);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.HEX_SOLVED, PuzzleType.HEX);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.FIBONACCI_SOLVED, PuzzleType.FIBONACCI);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.SLOPE_SOLVED, PuzzleType.SLOPE);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.MATRIX_SOLVED, PuzzleType.MATRIX);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.COMPLEX_SOLVED, PuzzleType.COMPLEX);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.VECTORS_SOLVED, PuzzleType.VECTORS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.SETS_SOLVED, PuzzleType.SETS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.WORK_SOLVED, PuzzleType.WORK);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.RATIOS_SOLVED, PuzzleType.RATIOS);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.INTEREST_SOLVED, PuzzleType.INTEREST);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.GRAPH_SOLVED, PuzzleType.GRAPH);
        measurePuzzleFamily(builder, userId, needed, AchievementRequirement.INEQUALITIES_SOLVED, PuzzleType.INEQUALITIES);
        boolean wantsPerfectDays = needed.contains(AchievementRequirement.PERFECT_PRESTIGE_DAYS);
        boolean wantsPerfectWeeks = needed.contains(AchievementRequirement.PERFECT_PRESTIGE_WEEKS);
        boolean wantsPerfectMonths = needed.contains(AchievementRequirement.PERFECT_PRESTIGE_MONTHS);
        boolean wantsPerfectYears = needed.contains(AchievementRequirement.PERFECT_PRESTIGE_YEARS);
        if (wantsPerfectDays || wantsPerfectWeeks || wantsPerfectMonths || wantsPerfectYears) {
            // A perfect day = a date whose completed tier-3 objectives cover
            // the whole daily set (challengesPerDay objectives that date).
            // All four capstones read the same distinct-date count; only the
            // thresholds differ (1, 7, 30, 365 days - Phases 39/41/43/45).
            int perDay = properties.challengesPerDay();
            long perfectDays = dailyProgress.countCompletedTier3ByDate(userId).stream()
                    .filter(row -> ((Number) row[1]).longValue() >= perDay)
                    .count();
            if (wantsPerfectDays) {
                builder.measure(AchievementRequirement.PERFECT_PRESTIGE_DAYS, perfectDays);
            }
            if (wantsPerfectWeeks) {
                builder.measure(AchievementRequirement.PERFECT_PRESTIGE_WEEKS, perfectDays);
            }
            if (wantsPerfectMonths) {
                builder.measure(AchievementRequirement.PERFECT_PRESTIGE_MONTHS, perfectDays);
            }
            if (wantsPerfectYears) {
                builder.measure(AchievementRequirement.PERFECT_PRESTIGE_YEARS, perfectDays);
            }
        }

        if (needed.contains(AchievementRequirement.ITEMS_OWNED)) {
            builder.measure(AchievementRequirement.ITEMS_OWNED, inventory.countByUserId(userId));
        }
        if (needed.contains(AchievementRequirement.ITEMS_EQUIPPED)) {
            builder.measure(AchievementRequirement.ITEMS_EQUIPPED, equipment.countByUserId(userId));
        }
        if (needed.contains(AchievementRequirement.SKILLS_UNLOCKED)) {
            builder.measure(AchievementRequirement.SKILLS_UNLOCKED, skills.countByUserId(userId));
        }
        if (needed.contains(AchievementRequirement.SKILL_LEVEL)) {
            Integer highest = skills.findHighestSkillLevel(userId);
            builder.measure(AchievementRequirement.SKILL_LEVEL, highest == null ? 0L : highest);
        }
        if (needed.contains(AchievementRequirement.BOSSES_DEFEATED)) {
            builder.measure(AchievementRequirement.BOSSES_DEFEATED,
                    encounters.countByUserIdAndStatus(userId, EncounterStatus.VICTORY));
        }
        if (needed.contains(AchievementRequirement.DISTINCT_BOSSES_DEFEATED)) {
            builder.measure(AchievementRequirement.DISTINCT_BOSSES_DEFEATED,
                    encounters.countDistinctBossesDefeated(userId));
        }
        if (needed.contains(AchievementRequirement.HIGHEST_PRESTIGE_MISSION_TIER)) {
            builder.measure(AchievementRequirement.HIGHEST_PRESTIGE_MISSION_TIER,
                    missions.findHighestPrestigeMissionTier(userId));
        }
        if (needed.contains(AchievementRequirement.HIGHEST_PRESTIGE_BOSS_TIER)) {
            builder.measure(AchievementRequirement.HIGHEST_PRESTIGE_BOSS_TIER,
                    encounters.findHighestPrestigeBossTier(userId));
        }
        if (needed.contains(AchievementRequirement.PRESTIGE3_MISSIONS_COMPLETED)) {
            builder.measure(AchievementRequirement.PRESTIGE3_MISSIONS_COMPLETED,
                    missions.countByUserIdAndPrestigeLevelGreaterThanEqual(userId, 3));
        }
        if (needed.contains(AchievementRequirement.PRESTIGE3_BOSSES_DEFEATED)) {
            builder.measure(AchievementRequirement.PRESTIGE3_BOSSES_DEFEATED,
                    encounters.countDistinctBossesDefeatedAtOrAboveTier(userId, 3));
        }
        if (needed.contains(AchievementRequirement.DAILY_CHALLENGES_COMPLETED)) {
            builder.measure(AchievementRequirement.DAILY_CHALLENGES_COMPLETED,
                    dailyProgress.countByUserIdAndCompletedTrue(userId));
        }
        if (needed.contains(AchievementRequirement.LOGIN_STREAK)) {
            builder.measure(AchievementRequirement.LOGIN_STREAK, currentStreak(userId));
        }
        if (needed.contains(AchievementRequirement.DUELS_WON)) {
            builder.measure(AchievementRequirement.DUELS_WON,
                    duels.countByWinnerIdAndStatus(userId, DuelStatus.COMPLETED));
        }

        return builder.build();
    }

    /**
     * The current streak length, zero for a player who has never been active.
     *
     * <p>Read from the streak row rather than recomputed, so a player who has not
     * played today still sees the streak they have rather than a broken one - the
     * reset belongs to their next activity, not to a read.
     */
    @Transactional(readOnly = true)
    public long currentStreak(UUID userId) {
        return streaks.findByUserId(userId)
                .map(row -> (long) row.getCurrentStreak())
                .orElse(0L);
    }

    /**
     * Every requirement type referenced by a catalogue.
     *
     * <p>Derived from the rows themselves, so adding an achievement that uses a new
     * requirement automatically causes that requirement to be measured.
     */
    public Set<AchievementRequirement> requirementsOf(Iterable<Achievement> catalogue) {
        Set<AchievementRequirement> needed = EnumSet.noneOf(AchievementRequirement.class);
        for (Achievement achievement : catalogue) {
            needed.add(achievement.getRequirement());
        }
        return needed;
    }

    private void measurePuzzleFamily(PlayerStats.Builder builder, UUID userId,
                                     Set<AchievementRequirement> needed,
                                     AchievementRequirement requirement, PuzzleType type) {
        if (!needed.contains(requirement)) {
            return;
        }
        builder.measure(requirement, puzzles.countSolvedMissionPuzzlesOfType(userId, type));
    }
}
