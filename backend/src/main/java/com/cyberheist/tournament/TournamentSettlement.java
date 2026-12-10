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
 * One closed tournament season (Phase 18).
 *
 * <p>Exists purely as the settlement marker: live standings are derived
 * from the duels table whenever they are read, but once a season has its
 * settlement row its prizes are final and can never be paid a second time.
 * The unique constraint on {@code season_start} is what makes that true
 * under concurrency, not just in the common case.
 */
@Entity
@Table(name = "tournament_settlements")
public class TournamentSettlement extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    /** The Monday the season started, in the business timezone. */
    @Column(name = "season_start", nullable = false)
    private LocalDate seasonStart;

    @Column(name = "settled_at", nullable = false)
    private Instant settledAt;

    protected TournamentSettlement() {
        // for JPA
    }

    public TournamentSettlement(UUID id, LocalDate seasonStart, Instant settledAt) {
        this.id = id;
        this.seasonStart = seasonStart;
        this.settledAt = settledAt;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getSeasonStart() {
        return seasonStart;
    }

    public Instant getSettledAt() {
        return settledAt;
    }
}
