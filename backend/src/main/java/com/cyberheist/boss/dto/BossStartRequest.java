package com.cyberheist.boss.dto;

/**
 * Optional start body (Phase 28): the only choice a client may state is
 * whether this run is a prestige rematch. The entry cost, first phase,
 * integrity, difficulties and rewards are all still decided from the
 * catalogue server-side - this DTO deliberately has no field that could
 * express them, and unknown fields are ignored rather than bound. Absent
 * entirely on a normal start.
 *
 * <p>{@code Boolean} (not primitive boolean) so a body without the flag -
 * or with only tampered extras - binds as {@code null} and reads as a
 * normal start, exactly as the bodiless start always behaved.
 *
 * @param prestige prestige rematch: requires a prior VICTORY over this boss
 */
public record BossStartRequest(Boolean prestige) {
}
