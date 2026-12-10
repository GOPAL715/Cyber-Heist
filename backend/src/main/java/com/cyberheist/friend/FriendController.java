package com.cyberheist.friend;

import com.cyberheist.activity.ActivityService;
import com.cyberheist.activity.dto.ActivityFeedItemResponse;
import com.cyberheist.common.ApiResponse;
import com.cyberheist.friend.dto.FriendProfileResponse;
import com.cyberheist.friend.dto.FriendRequestResponse;
import com.cyberheist.friend.dto.FriendSummaryResponse;
import com.cyberheist.friend.dto.SendFriendRequestRequest;
import com.cyberheist.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Friend graph endpoints. Every call acts as the authenticated caller:
 * there is no user-id parameter identifying whose friends to read or act
 * on, beyond naming the other party to a request, a removal, or a profile
 * view — each of which the service authorizes against the stored rows.
 */
@RestController
@RequestMapping("/api/v1/player/friends")
public class FriendController {

    private final FriendService friendService;
    private final ActivityService activityService;
    private final CurrentUser currentUser;

    public FriendController(FriendService friendService, ActivityService activityService, CurrentUser currentUser) {
        this.friendService = friendService;
        this.activityService = activityService;
        this.currentUser = currentUser;
    }

    /** Sends a request by username; sending back to a pending sender accepts theirs. */
    @PostMapping("/requests")
    public ApiResponse<FriendRequestResponse> send(@Valid @RequestBody SendFriendRequestRequest request) {
        return ApiResponse.of(friendService.sendRequest(currentUser.requireId(), request.username()),
                "Friend request sent");
    }

    /** Pending requests addressed to the caller. */
    @GetMapping("/requests/incoming")
    public ApiResponse<List<FriendRequestResponse>> incoming() {
        return ApiResponse.of(friendService.incoming(currentUser.requireId()));
    }

    /** Pending requests sent by the caller. */
    @GetMapping("/requests/outgoing")
    public ApiResponse<List<FriendRequestResponse>> outgoing() {
        return ApiResponse.of(friendService.outgoing(currentUser.requireId()));
    }

    /** Accepts a pending request addressed to the caller. */
    @PostMapping("/requests/{requestId}/accept")
    public ApiResponse<FriendRequestResponse> accept(@PathVariable UUID requestId) {
        return ApiResponse.of(friendService.accept(currentUser.requireId(), requestId), "Friend added");
    }

    /** Declines a pending request addressed to the caller. */
    @PostMapping("/requests/{requestId}/decline")
    public ApiResponse<FriendRequestResponse> decline(@PathVariable UUID requestId) {
        return ApiResponse.of(friendService.decline(currentUser.requireId(), requestId), "Friend request declined");
    }

    /** Accepted friends with headline stats. */
    @GetMapping
    public ApiResponse<List<FriendSummaryResponse>> friends() {
        return ApiResponse.of(friendService.friends(currentUser.requireId()));
    }

    /** Friends' recent activity (achievements, boss victories, level-ups), newest first. */
    @GetMapping("/activity")
    public ApiResponse<List<ActivityFeedItemResponse>> activity(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.of(activityService.feedFor(currentUser.requireId(), limit));
    }

    /** A friend's profile; 404 unless the pair are accepted friends. */
    @GetMapping("/{userId}/profile")
    public ApiResponse<FriendProfileResponse> profile(@PathVariable UUID userId) {
        return ApiResponse.of(friendService.profile(currentUser.requireId(), userId));
    }

    /** Removes a friendship. */
    @DeleteMapping("/{userId}")
    public ApiResponse<Void> remove(@PathVariable UUID userId) {
        friendService.removeFriend(currentUser.requireId(), userId);
        return ApiResponse.message("Friend removed");
    }
}
