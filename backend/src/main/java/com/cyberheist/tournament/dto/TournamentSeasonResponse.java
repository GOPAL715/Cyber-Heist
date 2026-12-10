package com.cyberheist.tournament.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * One tournament season (Phase 18): its standings, the caller's own
 * standing, the prize catalogue, and - once settled - who was actually paid.
 *
 * <p>{@code entries} holds ranks 1..50 and {@code self} is present whenever
 * the caller played a decided duel this season, even beyond the displayed
 * entries. {@code self} is null for a player who has not played yet this
 * season: they have no rank, and inventing one (total + 1) would be a
 * fiction the server does not otherwise tell.
 *
 * <p>{@code prizeRank} on an entry is the prize tier the player is in line
 * for (0 = none): the first three players in the standings with at least
 * one win. {@code awards} is empty while the season is live and carries
 * the settled snapshot - post-bonus amounts actually credited - afterwards.
 */
public record TournamentSeasonResponse(
        LocalDate seasonStart,
        LocalDate seasonEnd,
        String status,
        List<Entry> entries,
        Entry self,
        long totalPlayers,
        List<Prize> prizeCatalogue,
        List<Award> awards
) {

    /** One ranked player this season. Points: 3 per win, 1 per draw. */
    public record Entry(
            long rank,
            UUID userId,
            String username,
            int level,
            long points,
            long wins,
            long losses,
            long draws,
            long played,
            int prizeRank,
            long prizeExperience,
            long prizeCoins,
            String title,
            String avatarEmoji
    ) {
    }

    /** What a prize rank pays, before the winner's bonuses. */
    public record Prize(
            int rank,
            long experience,
            long coins
    ) {
    }

    /** A prize as settled: what was credited, under the snapshot points/wins. */
    public record Award(
            int prizeRank,
            UUID userId,
            String username,
            long points,
            long wins,
            long experienceAwarded,
            long coinsAwarded
    ) {
    }
}
