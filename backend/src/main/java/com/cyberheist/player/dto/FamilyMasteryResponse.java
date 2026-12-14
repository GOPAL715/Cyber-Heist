package com.cyberheist.player.dto;

/**
 * One puzzle family's mastery summary for a player (Phase 123).
 *
 * @param type                   the puzzle family code
 * @param label                  its player-facing label
 * @param attempts               submitted mission puzzles in this family
 *                               (expired attempts excluded - they measure
 *                               the clock, not knowledge)
 * @param solves                 of those, the ones answered correctly
 * @param mastery                0..100: difficulty-weighted accuracy
 *                               discounted by evidence volume, so a lucky
 *                               streak on three puzzles cannot read as mastery
 * @param trend                  IMPROVING, STEADY, DECLINING, or
 *                               INSUFFICIENT_DATA when fewer than six
 *                               attempts exist to compare halves
 * @param recommendedDifficulty  the difficulty the mastery estimate points
 *                               practice at next
 */
public record FamilyMasteryResponse(
        String type,
        String label,
        long attempts,
        long solves,
        int mastery,
        String trend,
        String recommendedDifficulty
) {
}
