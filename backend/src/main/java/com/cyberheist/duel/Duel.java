package com.cyberheist.duel;

import com.cyberheist.common.AuditableEntity;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One async puzzle duel between two friends.
 *
 * <p>Each side plays an equal-kind puzzle (same type and difficulty, own
 * seed and window) whenever they are ready after activation; see
 * {@link DuelService} for the decided rules. {@code winnerId} is null while
 * undecided and on draws/expiry without a solver.
 */
@Entity
@Table(name = "duels")
public class Duel extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "challenger_id", nullable = false)
    private UUID challengerId;

    @Column(name = "opponent_id", nullable = false)
    private UUID opponentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "puzzle_type", nullable = false, length = 16)
    private PuzzleType puzzleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 16)
    private MissionDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private DuelStatus status;

    @Column(name = "winner_id")
    private UUID winnerId;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Duel() {
    }

    public Duel(UUID id, UUID challengerId, UUID opponentId, PuzzleType puzzleType, MissionDifficulty difficulty) {
        this.id = id;
        this.challengerId = challengerId;
        this.opponentId = opponentId;
        this.puzzleType = puzzleType;
        this.difficulty = difficulty;
        this.status = DuelStatus.PENDING;
    }

    public UUID getId() { return id; }
    public UUID getChallengerId() { return challengerId; }
    public UUID getOpponentId() { return opponentId; }
    public PuzzleType getPuzzleType() { return puzzleType; }
    public MissionDifficulty getDifficulty() { return difficulty; }
    public DuelStatus getStatus() { return status; }
    public UUID getWinnerId() { return winnerId; }
    public Instant getActivatedAt() { return activatedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public boolean isParticipant(UUID userId) {
        return challengerId.equals(userId) || opponentId.equals(userId);
    }

    public void activate(Instant now) {
        this.status = DuelStatus.ACTIVE;
        this.activatedAt = now;
    }

    public void decline() {
        this.status = DuelStatus.DECLINED;
    }

    /** Decides the duel. {@code winner} is null for a draw. */
    public void complete(UUID winner, Instant now) {
        this.status = DuelStatus.COMPLETED;
        this.winnerId = winner;
        this.completedAt = now;
    }

    /** Ends an unresolved duel past its deadline. {@code winner} is null without a solver. */
    public void expire(UUID winner, Instant now) {
        this.status = DuelStatus.EXPIRED;
        this.winnerId = winner;
        this.completedAt = now;
    }
}
