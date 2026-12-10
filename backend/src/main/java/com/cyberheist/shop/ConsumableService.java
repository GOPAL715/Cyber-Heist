package com.cyberheist.shop;

import com.cyberheist.config.EnergyProperties;
import com.cyberheist.energy.EnergyService;
import com.cyberheist.exception.ConsumableException;
import com.cyberheist.exception.ItemNotFoundException;
import com.cyberheist.game.MilestoneRewardService;
import com.cyberheist.game.PlayerMilestoneService;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.player.PlayerProfileRepository;
import com.cyberheist.reward.Reward;
import com.cyberheist.shop.dto.ConsumableUseResponse;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Using a consumable: one unit of a stackable item, applied once, gone.
 *
 * <h2>The trust rule</h2>
 * The request carries exactly one thing — which owned inventory row to use.
 * Everything that matters is read from server rows: whether the item is a
 * consumable at all, which effect it has, and how large that effect is all
 * come from {@code items} and {@code item_effects}. There is no amount, type
 * or target field for a client to state, so a body (there is none declared)
 * could not inflate a restore or invent an effect.
 *
 * <h2>Concurrency</h2>
 * The profile row is locked and its energy refreshed first
 * ({@link EnergyService#lockAndRefresh}), in the same order every other
 * mutating path uses. Two simultaneous uses therefore serialise: the second
 * observes the quantity and balance the first left, so one unit cannot be
 * spent twice and an energy restore cannot race a mission start.
 *
 * <h2>Effects</h2>
 * Exactly one effect row per consumable is the catalogue contract (enforced
 * here as well as by seeding): {@code ENERGY_RESTORE} adds flat energy
 * clamped to the maximum, {@code EXPERIENCE_FLAT} pays XP through the same
 * bonus-and-grant pipeline milestone rewards use — bonuses apply, the level
 * curve applies, skill points are granted on level-ups. Anything else is a
 * catalogue error and is refused rather than guessed at.
 */
@Service
public class ConsumableService {

    private static final Logger log = LoggerFactory.getLogger(ConsumableService.class);

    private final EnergyService energyService;
    private final EnergyProperties energyProperties;
    private final PlayerProfileRepository profiles;
    private final PlayerInventoryRepository inventory;
    private final ItemRepository items;
    private final ItemEffectRepository effects;
    private final MilestoneRewardService milestoneRewards;
    private final PlayerMilestoneService milestoneService;

    public ConsumableService(EnergyService energyService,
                              EnergyProperties energyProperties,
                              PlayerProfileRepository profiles,
                              PlayerInventoryRepository inventory,
                              ItemRepository items,
                              ItemEffectRepository effects,
                              MilestoneRewardService milestoneRewards,
                              PlayerMilestoneService milestoneService) {
        this.energyService = energyService;
        this.energyProperties = energyProperties;
        this.profiles = profiles;
        this.inventory = inventory;
        this.items = items;
        this.effects = effects;
        this.milestoneRewards = milestoneRewards;
        this.milestoneService = milestoneService;
    }

    /**
     * Consumes one unit of the given owned item and applies its effect.
     *
     * @throws ConsumableException   the row is not owned, the item is not a
     *                               consumable, or its effect is unusable
     * @throws ItemNotFoundException the catalogue row behind the owned item vanished
     */
    @Transactional
    public ConsumableUseResponse use(UUID userId, UUID inventoryItemId) {
        // Lock + regeneration first: every figure below is read from the
        // current balance, and the lock serialises against concurrent uses.
        PlayerProfile profile = energyService.lockAndRefresh(userId);

        PlayerInventoryItem owned = inventory.findByIdAndUserId(inventoryItemId, userId)
                .orElseThrow(ConsumableException::notOwned);
        Item item = items.findById(owned.getItemId()).orElseThrow(ItemNotFoundException::new);
        if (item.getCategory() != ItemCategory.CONSUMABLE) {
            throw ConsumableException.notConsumable();
        }

        List<ItemEffect> itemEffects = effects.findByItemId(item.getId());
        if (itemEffects.size() != 1) {
            throw new ConsumableException("This item has no usable effect");
        }
        ItemEffect effect = itemEffects.get(0);

        long experienceGranted = 0;
        switch (effect.getEffectType()) {
            case ENERGY_RESTORE ->
                    profile.restoreEnergy(effect.getEffectValue(), energyProperties.maximum());
            case EXPERIENCE_FLAT -> {
                MilestoneRewardService.Payout payout = milestoneRewards.pay(
                        profile, new Reward(effect.getEffectValue(), 0));
                experienceGranted = payout.experience();
            }
            default -> throw new ConsumableException("This item has no usable effect");
        }

        profile.recordConsumableUse();
        profiles.save(profile);

        int remaining = owned.decrementQuantity();
        if (remaining == 0) {
            inventory.delete(owned);
        } else {
            inventory.save(owned);
        }

        log.info("Player {} used {} ({} +{}, {} left)", userId, item.getCode(),
                effect.getEffectType(), effect.getEffectValue(), remaining);

        // Phase 7 hook, inside this transaction: the daily counter moves and
        // milestones evaluate against the updated profile, exactly as a
        // purchase or a mission completion reports into the same door.
        milestoneService.consumableUsed(userId, profile);
        profiles.save(profile);

        return new ConsumableUseResponse(
                owned.getId(),
                item.getCode(),
                effect.getEffectType().name(),
                effect.getEffectValue(),
                experienceGranted,
                remaining,
                profile.getEnergy(),
                profile.getCoins(),
                profile.getExperience(),
                profile.getLevel());
    }
}
