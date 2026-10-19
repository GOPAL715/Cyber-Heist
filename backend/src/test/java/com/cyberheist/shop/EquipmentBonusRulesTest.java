package com.cyberheist.shop;

import java.time.Duration;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import com.cyberheist.reward.Reward;
import java.util.UUID;
import com.cyberheist.reward.RewardService;
import java.util.UUID;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import java.util.UUID;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The bonus arithmetic, with no database involved.
 *
 * <p>These are the rules the economy depends on, so they are pinned here rather
 * than only being observed through endpoints. In particular the rounding tests
 * exist because floating point was deliberately rejected: a payout that varied
 * with the binary representation of a decimal would be a real bug.
 */
class EquipmentBonusRulesTest {

    @Nested
    @DisplayName("percentage bonuses")
    class PercentBonuses {

        @ParameterizedTest(name = "{0} at +{1}% is {2}")
        @CsvSource({
                // base, percent, expected
                "50, 10, 55",    // 5 exactly
                "50, 5, 53",     // 2.5 rounds half up
                "28, 15, 32",    // 4.2 rounds down
                "120, 15, 138",  // 18 exactly
                "25, 8, 27",     // 2 exactly
                "190, 12, 213",  // 22.8 rounds up
                "1000, 30, 1300"
        })
        void roundsHalfUpDeterministically(long base, int percent, long expected) {
            assertThat(EquipmentBonusService.applyPercentBonus(base, percent)).isEqualTo(expected);
        }

        @Test
        @DisplayName("a zero or negative bonus changes nothing")
        void zeroBonusIsIdentity() {
            assertThat(EquipmentBonusService.applyPercentBonus(50, 0)).isEqualTo(50);
            assertThat(EquipmentBonusService.applyPercentBonus(50, -20)).isEqualTo(50);
        }

        @Test
        @DisplayName("never produces a negative amount")
        void neverNegative() {
            assertThat(EquipmentBonusService.applyPercentBonus(0, 50)).isZero();
        }

        @Test
        @DisplayName("is stable: the same inputs always give the same output")
        void isDeterministic() {
            for (int base = 1; base <= 200; base++) {
                for (int percent = 0; percent <= 50; percent++) {
                    long first = EquipmentBonusService.applyPercentBonus(base, percent);
                    long second = EquipmentBonusService.applyPercentBonus(base, percent);
                    assertThat(second).as("base=%d percent=%d", base, percent).isEqualTo(first);
                }
            }
        }
    }

    @Nested
    @DisplayName("energy discounts")
    class EnergyDiscounts {

        @ParameterizedTest(name = "{0} energy at {1}% is {2}")
        @CsvSource({
                "20, 10, 18",   // the documented example
                "20, 0, 20",
                // 50% is clamped to the 30% efficiency cap, so 10 becomes 7.
                "10, 50, 7",
                "18, 10, 16",
                "11, 10, 10"    // 9.9 rounds to 10
        })
        void discountsDeterministically(int base, int percent, int expected) {
            assertThat(EquipmentBonusService.applyEnergyDiscount(base, percent)).isEqualTo(expected);
        }

        @Test
        @DisplayName("never reduces a mission to free")
        void neverReachesZero() {
            // Even at the maximum efficiency a mission costs one energy.
            assertThat(EquipmentBonusService.applyEnergyDiscount(1, EquipmentBonusService.MAX_ENERGY_EFFICIENCY))
                    .isEqualTo(1);
            assertThat(EquipmentBonusService.applyEnergyDiscount(2, EquipmentBonusService.MAX_ENERGY_EFFICIENCY))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("is clamped to the efficiency cap even if given a larger bonus")
        void clampsToCap() {
            assertThat(EquipmentBonusService.applyEnergyDiscount(20, 100))
                    .isEqualTo(EquipmentBonusService.applyEnergyDiscount(
                            20, EquipmentBonusService.MAX_ENERGY_EFFICIENCY));
        }
    }

    @Nested
    @DisplayName("mission speed windows")
    class MissionSpeedWindows {

        @ParameterizedTest(name = "{0}s at +{1}% is {2}s")
        @CsvSource({
                "120, 0, 120",    // no bonus changes nothing
                "120, 5, 114",    // the starter laptop
                "120, 10, 108",   // RAPID_EXECUTION at max level
                "120, 15, 102",   // skill plus the best non-legendary deck
                "120, 25, 90",    // the strongest legal loadout in the shipped catalogue
                "120, 30, 84",    // the ceiling itself
                "120, 45, 84",    // above the ceiling is clamped, never exceeded
                "150, 5, 143",    // 142.5 rounds half up
                "60, 2, 59",      // 58.8 rounds to the nearest second
                "60, 7, 56"       // 55.8 rounds up
        })
        void shortensByTheClampedPercent(int baseSeconds, int percent, int expectedSeconds) {
            assertThat(EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(baseSeconds), percent))
                    .isEqualTo(Duration.ofSeconds(expectedSeconds));
        }

        @Test
        @DisplayName("a zero or negative bonus leaves the window alone")
        void zeroOrNegativeIsIdentity() {
            assertThat(EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(120), 0))
                    .isEqualTo(Duration.ofSeconds(120));
            assertThat(EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(120), -25))
                    .isEqualTo(Duration.ofSeconds(120));
        }

        @Test
        @DisplayName("never produces a non-positive window")
        void neverReachesZero() {
            // 0.7s rounds up to 1s; GeneratedPuzzle requires a positive window.
            assertThat(EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(1),
                    EquipmentBonusService.MAX_MISSION_SPEED)).isEqualTo(Duration.ofSeconds(1));
        }

        @Test
        @DisplayName("is stable and never lengthens a window")
        void isDeterministicAndNeverGrows() {
            for (int base = 1; base <= 200; base++) {
                for (int percent = -10; percent <= 60; percent++) {
                    Duration result = EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(base), percent);
                    assertThat(result).as("base=%d percent=%d", base, percent)
                            .isEqualTo(EquipmentBonusService.applySpeedBonus(Duration.ofSeconds(base), percent));
                    assertThat(result).as("base=%d percent=%d must not grow", base, percent)
                            .isLessThanOrEqualTo(Duration.ofSeconds(base));
                    assertThat(result).as("base=%d percent=%d must be positive", base, percent)
                            .isPositive();
                }
            }
        }
    }

    @Nested
    @DisplayName("caps")
    class Caps {

        @Test
        @DisplayName("clamp each effect type at its ceiling")
        void clampsEachType() {
            EquipmentBonusService service = new EquipmentBonusService(null, null, null);

            assertThat(service.cappedBonus(ItemEffectType.EXPERIENCE_BONUS, 500))
                    .isEqualTo(EquipmentBonusService.MAX_EXPERIENCE_BONUS);
            assertThat(service.cappedBonus(ItemEffectType.COIN_BONUS, 500))
                    .isEqualTo(EquipmentBonusService.MAX_COIN_BONUS);
            assertThat(service.cappedBonus(ItemEffectType.ENERGY_EFFICIENCY, 500))
                    .isEqualTo(EquipmentBonusService.MAX_ENERGY_EFFICIENCY);
            assertThat(service.cappedBonus(ItemEffectType.MISSION_SPEED, 500))
                    .isEqualTo(EquipmentBonusService.MAX_MISSION_SPEED);
            assertThat(service.cappedBonus(ItemEffectType.PUZZLE_BONUS, 500))
                    .isEqualTo(EquipmentBonusService.MAX_PUZZLE_BONUS);
        }

        @Test
        @DisplayName("leave an in-range total alone")
        void leavesInRangeAlone() {
            EquipmentBonusService service = new EquipmentBonusService(null, null, null);
            assertThat(service.cappedBonus(ItemEffectType.EXPERIENCE_BONUS, 25)).isEqualTo(25);
        }

        @Test
        @DisplayName("treat a negative total as zero")
        void floorsAtZero() {
            EquipmentBonusService service = new EquipmentBonusService(null, null, null);
            assertThat(service.cappedBonus(ItemEffectType.COIN_BONUS, -10)).isZero();
        }
    }

    @Nested
    @DisplayName("reward modification")
    class RewardModification {

        @Test
        @DisplayName("adds base and equipment bonus to reach the final reward")
        void addsBonusToBase() {
            Reward finalReward = RewardService.applyBonuses(
                    new Reward(50, 25), Map.of(ItemEffectType.EXPERIENCE_BONUS, 10));

            assertThat(finalReward.experience()).isEqualTo(55);
            assertThat(finalReward.coins()).isEqualTo(25);
        }

        @Test
        @DisplayName("leaves a reward untouched with no bonuses")
        void noBonusesIsIdentity() {
            Reward base = new Reward(50, 25);
            assertThat(RewardService.applyBonuses(base, Map.of())).isEqualTo(base);
        }

        @Test
        @DisplayName("applies each type to its own amount")
        void appliesTypesIndependently() {
            Reward result = RewardService.applyBonuses(
                    new Reward(100, 200),
                    Map.of(ItemEffectType.EXPERIENCE_BONUS, 50, ItemEffectType.COIN_BONUS, 25));

            assertThat(result.experience()).isEqualTo(150);
            assertThat(result.coins()).isEqualTo(250);
        }

        @Test
        @DisplayName("ignores PUZZLE_BONUS: milestones and boss wins are not solved puzzles")
        void plainApplyIgnoresPuzzleBonus() {
            Reward base = new Reward(50, 25);
            assertThat(RewardService.applyBonuses(base, Map.of(ItemEffectType.PUZZLE_BONUS, 10)))
                    .isEqualTo(base);
        }

        @Test
        @DisplayName("a puzzle bonus raises XP only, never coins")
        void puzzleBonusTouchesExperienceOnly() {
            Reward result = RewardService.applyPuzzleSolveBonuses(
                    new Reward(50, 25), Map.of(ItemEffectType.PUZZLE_BONUS, 10));

            assertThat(result.experience()).isEqualTo(55);
            assertThat(result.coins()).isEqualTo(25);
        }

        @Test
        @DisplayName("puzzle and experience bonuses sum before the single rounding step")
        void puzzleBonusStacksAdditively() {
            // 10% + 10% is 20%, giving 60. Compounding second would give 61
            // (55 x 1.10 = 60.5, rounded up), which is not what a player was shown.
            Reward result = RewardService.applyPuzzleSolveBonuses(
                    new Reward(50, 25),
                    Map.of(ItemEffectType.EXPERIENCE_BONUS, 10, ItemEffectType.PUZZLE_BONUS, 10));

            assertThat(result.experience()).isEqualTo(60);
            assertThat(result.coins()).isEqualTo(25);
        }

        @Test
        @DisplayName("a solved mission's XP is bounded by the two separate ceilings")
        void puzzleBonusStopsAtItsCap() {
            // PlayerBonusService already clamps each type; this pins the combined
            // maximum a mission solve can reach: base + 50% + 30% = base + 80%.
            Reward result = RewardService.applyPuzzleSolveBonuses(
                    new Reward(100, 200),
                    Map.of(ItemEffectType.EXPERIENCE_BONUS, 50,
                            ItemEffectType.PUZZLE_BONUS, 30,
                            ItemEffectType.COIN_BONUS, 50));

            assertThat(result.experience()).isEqualTo(180);
            assertThat(result.coins()).isEqualTo(300);
        }

        @Test
        @DisplayName("rounds the summed puzzle percentage half up")
        void puzzleBonusRoundsHalfUp() {
            Reward result = RewardService.applyPuzzleSolveBonuses(
                    new Reward(25, 0), Map.of(ItemEffectType.PUZZLE_BONUS, 10));

            assertThat(result.experience()).isEqualTo(28);
        }

        @Test
        @DisplayName("a zero puzzle bonus is identity")
        void zeroPuzzleBonusChangesNothing() {
            Reward base = new Reward(50, 25);
            assertThat(RewardService.applyPuzzleSolveBonuses(base, Map.of())).isEqualTo(base);
        }
    }
}