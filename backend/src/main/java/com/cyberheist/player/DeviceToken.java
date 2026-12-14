package com.cyberheist.player;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * One registered mobile push token (Phase 128). A device identifier,
 * not a credential: it authenticates nothing and only routes
 * notifications to the account that registered it on that device.
 */
@Entity
@Table(name = "device_tokens")
public class DeviceToken extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token", nullable = false, length = 512)
    private String token;

    @Column(name = "platform", nullable = false, length = 16)
    private String platform;

    protected DeviceToken() {
        // for JPA
    }

    public DeviceToken(UUID id, UUID userId, String token, String platform) {
        this.id = id;
        this.userId = userId;
        this.token = token;
        this.platform = platform;
    }

    /** Refreshes the platform label when a known token re-registers. */
    public void refreshPlatform(String platform) {
        this.platform = platform;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getToken() {
        return token;
    }

    public String getPlatform() {
        return platform;
    }
}
