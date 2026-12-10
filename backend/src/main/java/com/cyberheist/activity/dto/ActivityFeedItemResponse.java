package com.cyberheist.activity.dto;

import java.time.Instant;
import java.util.UUID;

/** One entry in a friends activity feed. */
public record ActivityFeedItemResponse(
        UUID id,
        UUID userId,
        String username,
        String type,
        String detail,
        Instant createdAt
) {
}
