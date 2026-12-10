package com.cyberheist.activity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

/**
 * One feed-worthy event produced by a player (Phase 11).
 *
 * <p>Immutable and append-only by construction: no setters, and the
 * timestamp is assigned by the database-side creation hook rather than the
 * caller, so an event cannot be backdated. Detail is a human-readable
 * summary frozen at event time (achievement name, boss name, level reached).
 */
@Entity
@Table(name = "activity_events")
public class ActivityEvent {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 32)
    private ActivityType activityType;

    @Column(name = "detail", nullable = false, length = 200)
    private String detail;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ActivityEvent() {
    }

    public ActivityEvent(UUID id, UUID userId, ActivityType activityType, String detail) {
        this.id = id;
        this.userId = userId;
        this.activityType = activityType;
        this.detail = detail;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public ActivityType getActivityType() { return activityType; }
    public String getDetail() { return detail; }
    public Instant getCreatedAt() { return createdAt; }
}
