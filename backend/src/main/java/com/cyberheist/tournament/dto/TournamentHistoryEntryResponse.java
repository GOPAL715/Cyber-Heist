package com.cyberheist.tournament.dto;

import java.time.LocalDate;

/**
 * The caller's own line in one tournament season (Phase 22): where they
 * finished, what the season paid them, and the figures behind it.
 *
 * <p>Derived from the same decided-duel standings the season boards show,
 * plus the settled award row when there is one - {@code prizeExperienceAwarded}
 * and {@code prizeCoinsAwarded} are the amounts actually credited
 * (bonuses included) and are null until the season settles with a prize
 * for this player. {@code prizeRank} is the tier in line for / taken
 * (0 = none), following the same first-three-with-a-win rule settlement pays by.
 */
public record TournamentHistoryEntryResponse(
        LocalDate seasonStart,
        LocalDate seasonEnd,
        String status,
        long rank,
        long points,
        long wins,
        long losses,
        long draws,
        long played,
        int prizeRank,
        Long prizeExperienceAwarded,
        Long prizeCoinsAwarded
) {
}
