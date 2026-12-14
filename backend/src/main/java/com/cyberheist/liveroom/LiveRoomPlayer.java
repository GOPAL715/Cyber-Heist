package com.cyberheist.liveroom;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One player's seat in a live room (Phase 124). Scores accumulate
 * server-side per answered question; {@code lastAnsweredIndex} is
 * what makes a resubmitted answer to the same question free to
 * reject instead of double-counting speed points.
 */
@Entity
@Table(name = "live_room_players")
public class LiveRoomPlayer extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "points", nullable = false)
    private int points;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "answered_count", nullable = false)
    private int answeredCount;

    @Column(name = "last_answered_index", nullable = false)
    private int lastAnsweredIndex;

    protected LiveRoomPlayer() {
        // for JPA
    }

    public LiveRoomPlayer(UUID id, UUID roomId, UUID userId, String displayName, Instant joinedAt) {
        this.id = id;
        this.roomId = roomId;
        this.userId = userId;
        this.displayName = displayName;
        this.joinedAt = joinedAt;
        this.points = 0;
        this.correctCount = 0;
        this.answeredCount = 0;
        this.lastAnsweredIndex = 0;
    }

    /** Records one judged answer to the room's current question. */
    public void recordAnswer(int questionIndex, boolean correct, int pointsAwarded) {
        this.lastAnsweredIndex = questionIndex;
        this.answeredCount++;
        if (correct) {
            this.correctCount++;
        }
        this.points += pointsAwarded;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRoomId() {
        return roomId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public int getPoints() {
        return points;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getAnsweredCount() {
        return answeredCount;
    }

    public int getLastAnsweredIndex() {
        return lastAnsweredIndex;
    }
}
