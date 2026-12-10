package com.cyberheist.friend.dto;

import com.cyberheist.friend.FriendRequest;
import java.time.Instant;
import java.util.UUID;

/** One directed friend request as either side sees it. */
public record FriendRequestResponse(
        UUID id,
        String fromUsername,
        String toUsername,
        String status,
        Instant createdAt
) {
    public static FriendRequestResponse of(FriendRequest request, String fromUsername, String toUsername) {
        return new FriendRequestResponse(
                request.getId(),
                fromUsername,
                toUsername,
                request.getStatus().name(),
                request.getCreatedAt());
    }
}
