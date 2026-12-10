package com.cyberheist.shop.dto;

import java.util.UUID;

/**
 * Outcome of using one consumable unit.
 *
 * @param inventoryItemId   the inventory row the unit came from
 * @param itemCode          catalogue code of the item used
 * @param effectType        the applied effect's type, from the catalogue row
 * @param effectValue       the catalogue effect value (energy restored before
 *                          clamping, or base XP before bonuses)
 * @param experienceGranted XP actually credited after bonuses (0 for energy items)
 * @param quantityRemaining units left on the stack (0 when the row was deleted)
 * @param energy            energy balance afterwards (regeneration refreshed first)
 * @param coins             coin balance afterwards
 * @param experience        cumulative XP afterwards
 * @param level             level afterwards
 */
public record ConsumableUseResponse(
        UUID inventoryItemId,
        String itemCode,
        String effectType,
        int effectValue,
        long experienceGranted,
        int quantityRemaining,
        int energy,
        long coins,
        long experience,
        int level
) {
}
