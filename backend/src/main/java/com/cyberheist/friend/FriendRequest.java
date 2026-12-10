package com.cyberheist.friend;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * One directed friend request (Phase 10).
 *
 * <p>Friendship is derived from this table: an {@code ACCEPTED} row in
 * either direction means the pair are friends. The service keeps at most
 * one row per unordered pair in practice (sending back to a pending sender
 * accepts their row instead of creating a second), but the schema only
 * guarantees uniqueness per directed pair — the service is the enforcer of
 * the stronger rule, under the profile-row lock of the acting player.
 */
@Entity
@Table(name = "friend_requests")
public class FriendRequest extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "addressee_id", nullable = false)
    private UUID addresseeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private FriendRequestStatus status;

    protected FriendRequest() {
    }

    public FriendRequest(UUID id, UUID requesterId, UUID addresseeId) {
        this.id = id;
        this.requesterId = requesterId;
        this.addresseeId = addresseeId;
        this.status = FriendRequestStatus.PENDING;
    }

    public UUID getId() { return id; }
    public UUID getRequesterId() { return requesterId; }
    public UUID getAddresseeId() { return addresseeId; }
    public FriendRequestStatus getStatus() { return status; }

    public void accept() {
        this.status = FriendRequestStatus.ACCEPTED;
    }

    public void decline() {
        this.status = FriendRequestStatus.DECLINED;
    }

    /** Reopens a declined request when the same player asks again. */
    public void reopen() {
        this.status = FriendRequestStatus.PENDING;
    }
}
