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
import java.util.UUID;

/**
 * One player's place in the random-opponent queue (Phase 14).
 *
 * <p>At most one row per player (unique user), holding the terms they
 * searched with. The row is deleted rather than updated when terms change
 * or the wait goes stale, so {@code created_at} always means "searching
 * since" for the terms on the row — the fairness order matching uses.
 */
@Entity
@Table(name = "matchmaking_queue")
public class MatchmakingEntry extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "puzzle_type", nullable = false, length = 16)
    private PuzzleType puzzleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 16)
    private MissionDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private MatchmakingStatus status;

    @Column(name = "duel_id")
    private UUID duelId;

    protected MatchmakingEntry() {
    }

    public MatchmakingEntry(UUID id, UUID userId, PuzzleType puzzleType, MissionDifficulty difficulty) {
        this.id = id;
        this.userId = userId;
        this.puzzleType = puzzleType;
        this.difficulty = difficulty;
        this.status = MatchmakingStatus.WAITING;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public PuzzleType getPuzzleType() { return puzzleType; }
    public MissionDifficulty getDifficulty() { return difficulty; }
    public MatchmakingStatus getStatus() { return status; }
    public UUID getDuelId() { return duelId; }

    public boolean hasTerms(PuzzleType otherType, MissionDifficulty otherDifficulty) {
        return puzzleType == otherType && difficulty == otherDifficulty;
    }

    public void markMatched(UUID duelId) {
        this.status = MatchmakingStatus.MATCHED;
        this.duelId = duelId;
    }
}
