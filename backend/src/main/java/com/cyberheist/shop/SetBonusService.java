package com.cyberheist.shop;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Set bonuses (Phase 9): what equipping matching pieces is worth.
 *
 * <p>A set grants cumulative threshold bonuses — at 5 pieces a player gets
 * both its 3-piece and its 5-piece rows. Totals returned here are raw and
 * uncapped, exactly like the equipment and skill sources: this service
 * counts pieces and reads threshold rows, and {@code PlayerBonusService}
 * applies the one global ceiling to the combined sum. That ordering is the
 * whole point — a set bonus that bypassed the cap would quietly raise the
 * economy ceilings the other sources are balanced against.
 */
@Service
public class SetBonusService {

    private final PlayerEquipmentRepository equipment;
    private final PlayerInventoryRepository inventory;
    private final ItemRepository items;
    private final ItemSetRepository sets;
    private final SetEffectRepository setEffects;

    public SetBonusService(PlayerEquipmentRepository equipment,
                           PlayerInventoryRepository inventory,
                           ItemRepository items,
                           ItemSetRepository sets,
                           SetEffectRepository setEffects) {
        this.equipment = equipment;
        this.inventory = inventory;
        this.items = items;
        this.sets = sets;
        this.setEffects = setEffects;
    }

    /** Raw (uncapped) set-bonus totals per effect type for the current loadout. */
    @Transactional(readOnly = true)
    public Map<ItemEffectType, Integer> bonusesFor(UUID userId) {
        Map<String, Integer> counts = equippedCounts(userId);
        if (counts.isEmpty()) {
            return Map.of();
        }
        Map<ItemEffectType, Integer> totals = new EnumMap<>(ItemEffectType.class);
        for (SetEffect effect : setEffects.findBySetCodeInOrderBySetCodeAscPiecesRequiredAsc(counts.keySet())) {
            if (counts.getOrDefault(effect.getSetCode(), 0) >= effect.getPiecesRequired()) {
                totals.merge(effect.getEffectType(), effect.getEffectValue(), Integer::sum);
            }
        }
        return Map.copyOf(totals);
    }

    /** Every set in the catalogue with this player's progress toward it, for the loadout screen. */
    @Transactional(readOnly = true)
    public List<SetProgress> progressFor(UUID userId) {
        Map<String, Integer> counts = equippedCounts(userId);
        List<ItemSet> catalogue = sets.findAll();
        catalogue.sort(Comparator.comparing(ItemSet::getCode));
        if (catalogue.isEmpty()) {
            return List.of();
        }

        Map<String, Map<Integer, Map<ItemEffectType, Integer>>> effectsBySet = new HashMap<>();
        for (SetEffect effect : setEffects.findBySetCodeInOrderBySetCodeAscPiecesRequiredAsc(
                catalogue.stream().map(ItemSet::getCode).toList())) {
            effectsBySet.computeIfAbsent(effect.getSetCode(), key -> new LinkedHashMap<>())
                    .computeIfAbsent(effect.getPiecesRequired(), key -> new EnumMap<>(ItemEffectType.class))
                    .merge(effect.getEffectType(), effect.getEffectValue(), Integer::sum);
        }

        List<SetProgress> progress = new ArrayList<>(catalogue.size());
        for (ItemSet set : catalogue) {
            int equipped = counts.getOrDefault(set.getCode(), 0);
            List<Threshold> thresholds = effectsBySet.getOrDefault(set.getCode(), Map.of()).entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> new Threshold(
                            entry.getKey(),
                            Map.copyOf(entry.getValue()),
                            equipped >= entry.getKey()))
                    .toList();
            progress.add(new SetProgress(
                    set.getCode(),
                    set.getName(),
                    set.getDescription(),
                    equipped,
                    (int) items.countBySetCode(set.getCode()),
                    thresholds));
        }
        return progress;
    }

    /** Equipped pieces per set code; sets with no equipped piece are absent. */
    private Map<String, Integer> equippedCounts(UUID userId) {
        List<PlayerEquipment> equippedRows = equipment.findByUserId(userId);
        if (equippedRows.isEmpty()) {
            return Map.of();
        }
        Set<UUID> inventoryIds = new HashSet<>();
        equippedRows.forEach(row -> inventoryIds.add(row.getInventoryItemId()));
        Set<UUID> itemIds = new HashSet<>();
        inventory.findAllById(inventoryIds).forEach(row -> itemIds.add(row.getItemId()));
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> counts = new HashMap<>();
        items.findAllById(itemIds).forEach(item -> {
            if (item.getSetCode() != null) {
                counts.merge(item.getSetCode(), 1, Integer::sum);
            }
        });
        return counts;
    }

    /** One set's current standing in a loadout. */
    public record SetProgress(
            String code,
            String name,
            String description,
            int equippedPieces,
            int totalPieces,
            List<Threshold> thresholds
    ) {
    }

    /** One cumulative threshold of a set, and whether the loadout meets it. */
    public record Threshold(
            int piecesRequired,
            Map<ItemEffectType, Integer> effects,
            boolean active
    ) {
    }
}
