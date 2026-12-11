package com.cyberheist.mission.dto;

/**
 * Optional mission-start body (Phase 31): the only choice a client may
 * state is the prestige tier of the run. Energy cost, puzzle, difficulty
 * and rewards are all decided from the mission row server-side.
 *
 * <p>{@code Integer} (not primitive int) so a body without the tier - or
 * with only tampered extras - binds as {@code null} and reads as a
 * normal start, exactly as the bodiless start always behaved. The server
 * proves the tier is unlocked from its own progress rows either way.
 *
 * @param prestigeLevel 0 normal, 1..3 prestige tiers (null reads as 0)
 */
public record MissionStartRequest(Integer prestigeLevel) {
}
