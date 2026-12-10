package com.cyberheist.game;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.achievement.Achievement;
import com.cyberheist.achievement.AchievementService;
import com.cyberheist.bonus.PlayerBonusService;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.reward.Reward;
import com.cyberheist.shop.EquipmentBonusService;
import com.cyberheist.shop.EquipmentSlot;
import com.cyberheist.shop.ItemEffectType;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Milestone rewards travel the same reward pipeline as mission rewards.
 *
 * <p>The property worth protecting is that the Phase 7 payout does not quietly
 * bypass Phase 5's modifiers: an achievement paid while a bonus item is equipped
 * must credit the bonus-adjusted amount, both in the notification and in the
 * profile. The test equips genuine catalogue items and lets the real
 * {@link MilestoneRewardService#pay} path run, rather than calling the preview
 * arithmetic on its own.
 */
class MilestoneBonusIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private AchievementService achievements;

    @Autowired
    private PlayerBonusService bonuses;

    @Test
    @DisplayName("an achievement payout is raised by the equipped item bonuses")
    void achievementPayoutIncludesEquipmentBonuses() throws Exception {
        String email = "milestone_bonus@example.com";
        String token = signInNewPlayer("milestone_bonus", email);
        setCoins(email, 5000);

        // The loadout is in place before the milestone is reached, so the payout
        // under test is the one that must carry the modifiers.
        purchase(token, itemId("NEURAL_PROCESSOR"));
        equip(token, EquipmentSlot.PROCESSOR,
                ownedItem(email, "NEURAL_PROCESSOR").orElseThrow().getId());
        purchase(token, itemId("GHOST_PROTOCOL"));
        equip(token, EquipmentSlot.NETWORK,
                ownedItem(email, "GHOST_PROTOCOL").orElseThrow().getId());

        assertThat(bonuses.bonusFor(userIdOf(email), ItemEffectType.EXPERIENCE_BONUS))
                .as("Neural Processor contributes ten percent XP")
                .isEqualTo(10);
        assertThat(bonuses.bonusFor(userIdOf(email), ItemEffectType.COIN_BONUS))
                .as("Ghost Protocol contributes twelve percent coins")
                .isEqualTo(12);

        // Reaching the threshold is not itself a payout; the evaluation below is.
        levelUpTo(email, 5);

        PlayerProfile before = profileOf(email);
        List<MilestoneUnlock> paid = achievements.evaluate(userIdOf(email), null);

        MilestoneUnlock risingHacker = paid.stream()
                .filter(unlock -> "RISING_HACKER".equals(unlock.code()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the level-five milestone was not paid"));

        Achievement achievement = achievementRepository
                .findByCodeAndActiveTrue("RISING_HACKER")
                .orElseThrow();
        Reward base = achievement.reward();

        assertThat(risingHacker.experience())
                .as("the notification must report the catalogue XP plus the item bonus")
                .isEqualTo(EquipmentBonusService.applyPercentBonus(base.experience(), 10))
                .isGreaterThan(base.experience());
        assertThat(risingHacker.coins())
                .as("the notification must report the catalogue coins plus the item bonus")
                .isEqualTo(EquipmentBonusService.applyPercentBonus(base.coins(), 12))
                .isGreaterThan(base.coins());

        // And the profile really moved by what was reported, not by the bases.
        PlayerProfile after = profileOf(email);
        assertThat(after.getExperience() - before.getExperience())
                .isEqualTo(paid.stream().mapToLong(MilestoneUnlock::experience).sum());
        assertThat(after.getCoins() - before.getCoins())
                .isEqualTo(paid.stream().mapToLong(MilestoneUnlock::coins).sum());
    }
}
