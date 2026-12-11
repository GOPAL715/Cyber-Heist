package com.cyberheist.boss.dto;

/**
 * Optional start body (Phase 28, tiered Phase 29): the only choice a
 * client may state is the prestige tier of the run. The entry cost, first
 * phase, integrity, difficulties and rewards are all still decided from
 * the catalogue server-side - this DTO deliberately has no field that
 * could express them, and unknown fields are ignored rather than bound.
 * Absent entirely (or null) on a normal start.
 *
 * <p>{@code Integer} (not primitive int) so a body without the tier - or
 * with only tampered extras - binds as {@code null} and reads as a
 * normal start, exactly as the bodiless start always behaved. The server
 * proves the tier is unlocked from its own victory rows either way.
 *
 * @param prestigeLevel 0 normal, 1..3 prestige tiers (null reads as 0)
 */
public record BossStartRequest(Integer prestigeLevel) {
}
