package com.cyberheist.shop.dto;

import com.cyberheist.shop.EquipmentSlot;
import java.util.List;

public record EquipmentListResponse(
        List<SlotView> equipment,
        List<BonusView> bonuses,
        List<SetView> sets
) {
    public record SlotView(EquipmentSlot slot, InventoryItemResponse item) {
    }

    public record BonusView(String type, int percent) {
    }

    /**
     * One set's standing in this loadout: how many pieces are equipped, and
     * each cumulative threshold with whether it is currently granted. Effect
     * values here are the catalogue threshold amounts; the combined,
     * capped totals the reward paths apply are in {@code bonuses} plus the
     * set contribution PlayerBonusService folds in.
     */
    public record SetView(
            String code,
            String name,
            String description,
            int equippedPieces,
            int totalPieces,
            List<ThresholdView> thresholds
    ) {
    }

    public record ThresholdView(int piecesRequired, List<BonusView> effects, boolean active) {
    }
}
