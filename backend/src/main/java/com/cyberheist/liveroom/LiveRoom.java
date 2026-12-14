package com.cyberheist.liveroom;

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
 * A live room (Phase 124): a host-created, code-joined race through a
 * fixed number of generated puzzles, scored server-side as answers
 * land. Only the current question's seed is stored; the challenge
 * itself is re-derived per read, like every puzzle in the game.
 */
@Entity
@Table(name = "live_rooms")
public class LiveRoom extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 6)
    private String code;

    @Column(name = "host_user_id", nullable = false)
    private UUID hostUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private LiveRoomStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "puzzle_type", nullable = false, length = 32)
    private PuzzleType puzzleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 16)
    private MissionDifficulty difficulty;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "current_question_index", nullable = false)
    private int currentQuestionIndex;

    @Column(name = "current_seed")
    private Long currentSeed;

    @Column(name = "current_puzzle_id")
    private UUID currentPuzzleId;

    @Column(name = "current_started_at")
    private Instant currentStartedAt;

    @Column(name = "awards_granted", nullable = false)
    private boolean awardsGranted;

    protected LiveRoom() {
        // for JPA
    }

    public LiveRoom(UUID id, String code, UUID hostUserId, PuzzleType puzzleType,
                    MissionDifficulty difficulty, int questionCount) {
        this.id = id;
        this.code = code;
        this.hostUserId = hostUserId;
        this.status = LiveRoomStatus.WAITING;
        this.puzzleType = puzzleType;
        this.difficulty = difficulty;
        this.questionCount = questionCount;
        this.currentQuestionIndex = 0;
        this.awardsGranted = false;
    }

    /** Deals the next question: stores only its seed, never the answer. */
    public void dealQuestion(long seed, UUID puzzleId, Instant startedAt) {
        this.currentQuestionIndex++;
        this.currentSeed = seed;
        this.currentPuzzleId = puzzleId;
        this.currentStartedAt = startedAt;
    }

    public void activate() {
        this.status = LiveRoomStatus.ACTIVE;
    }

    public void finish() {
        this.status = LiveRoomStatus.FINISHED;
    }

    public void markAwardsGranted() {
        this.awardsGranted = true;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public UUID getHostUserId() {
        return hostUserId;
    }

    public LiveRoomStatus getStatus() {
        return status;
    }

    public PuzzleType getPuzzleType() {
        return puzzleType;
    }

    public MissionDifficulty getDifficulty() {
        return difficulty;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public Long getCurrentSeed() {
        return currentSeed;
    }

    public UUID getCurrentPuzzleId() {
        return currentPuzzleId;
    }

    public Instant getCurrentStartedAt() {
        return currentStartedAt;
    }

    public boolean isAwardsGranted() {
        return awardsGranted;
    }
}
