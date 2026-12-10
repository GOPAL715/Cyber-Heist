package com.cyberheist.tournament;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A tournament prize actually paid (Phase 18).
 *
 * <p>The amounts are the ones that were credited - after the ordinary
 * reward bonuses - not the catalogue promise, and {@code points}/{@code wins}
 * are the snapshot figures the prize was earned under. Together with the
 * settlement row this makes the payout auditable and exactly-once:
 * {@code UNIQUE (season_start, user_id)} forbids paying a player twice for
 * one season, and {@code UNIQUE (season_start, prize_rank)} forbids paying
 * a prize rank twice.
 */
@Entity
@Table(name = "tournament_prize_awards")
public class TournamentPrizeAward extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "season_start", nullable = false)
    private LocalDate seasonStart;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** 1, 2 or 3 - the prize tier this player took (first three win-holders). */
    @Column(name = "prize_rank", nullable = false)
    private int prizeRank;

    @Column(name = "points", nullable = false)
    private int points;

    @Column(name = "wins", nullable = false)
    private int wins;

    /** XP actually credited, bonuses included. */
    @Column(name = "xp_awarded", nullable = false)
    private long xpAwarded;

    /** Coins actually credited, bonuses included. */
    @Column(name = "coins_awarded", nullable = false)
    private long coinsAwarded;

    @Column(name = "awarded_at", nullable = false)
    private Instant awardedAt;

    protected TournamentPrizeAward() {
        // for JPA
    }

    public TournamentPrizeAward(UUID id, LocalDate seasonStart, UUID userId, int prizeRank,
                                int points, int wins, long xpAwarded, long coinsAwarded,
                                Instant awardedAt) {
        this.id = id;
        this.seasonStart = seasonStart;
        this.userId = userId;
        this.prizeRank = prizeRank;
        this.points = points;
        this.wins = wins;
        this.xpAwarded = xpAwarded;
        this.coinsAwarded = coinsAwarded;
        this.awardedAt = awardedAt;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getSeasonStart() {
        return seasonStart;
    }

    public UUID getUserId() {
        return userId;
    }

    public int getPrizeRank() {
        return prizeRank;
    }

    public int getPoints() {
        return points;
    }

    public int getWins() {
        return wins;
    }

    public long getXpAwarded() {
        return xpAwarded;
    }

    public long getCoinsAwarded() {
        return coinsAwarded;
    }

    public Instant getAwardedAt() {
        return awardedAt;
    }
}
