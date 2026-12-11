package com.cyberheist.activity;

import com.cyberheist.activity.dto.ActivityFeedItemResponse;
import com.cyberheist.common.ApiResponse;
import com.cyberheist.security.CurrentUser;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The everyone activity feed (Phase 20).
 *
 * <p>Authenticated like every player endpoint, and resolved against the
 * caller's identity: their own events are never in their global feed.
 * Only the public event summaries the friends feed already showed are
 * exposed - usernames and frozen detail strings, nothing about accounts.
 * The friends-scoped feed stays where it was, under {@code /friends}.
 */
@RestController
@RequestMapping("/api/v1/player/activity")
public class ActivityController {

    private final ActivityService activityService;
    private final CurrentUser currentUser;

    public ActivityController(ActivityService activityService, CurrentUser currentUser) {
        this.activityService = activityService;
        this.currentUser = currentUser;
    }

    /**
     * Everyone's recent public activity (achievements, bosses, levels, duels,
     * tournament prizes), newest first. Page further with
     * {@code before} + {@code beforeId} from the last item of the previous
     * page (both required, Phase 23).
     */
    @GetMapping("/global")
    public ApiResponse<List<ActivityFeedItemResponse>> global(
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String before,
            @RequestParam(required = false) UUID beforeId) {
        Instant beforeCreatedAt = null;
        if (before != null) {
            try {
                beforeCreatedAt = Instant.parse(before);
            } catch (DateTimeParseException ex) {
                throw ActivityException.invalidCursor();
            }
        }
        return ApiResponse.of(activityService.publicFeedFor(
                currentUser.requireId(), limit, beforeCreatedAt, beforeId));
    }
}
