package com.cyberheist.tournament;

import java.util.Arrays;
import java.util.Optional;

/**
 * The tournament prize catalogue (Phase 18): what each of the top three
 * prize positions pays.
 *
 * <p>Amounts are the base catalogue figures. They are paid through
 * {@code MilestoneRewardService}, so a player's equipment/skill bonuses
 * still apply on top - the same rule every other reward in the game lives
 * under. What is stored on the award row is what was actually credited.
 */
public enum TournamentPrize {

    FIRST(1, 500, 1000),
    SECOND(2, 300, 600),
    THIRD(3, 150, 300);

    private final int rank;
    private final long experience;
    private final long coins;

    TournamentPrize(int rank, long experience, long coins) {
        this.rank = rank;
        this.experience = experience;
        this.coins = coins;
    }

    public int rank() {
        return rank;
    }

    public long experience() {
        return experience;
    }

    public long coins() {
        return coins;
    }

    /** The catalogue prize for a prize rank, or empty outside 1..3. */
    public static Optional<TournamentPrize> forRank(int rank) {
        return Arrays.stream(values()).filter(prize -> prize.rank == rank).findFirst();
    }
}
