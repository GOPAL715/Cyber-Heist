package com.cyberheist.leaderboard;

import com.cyberheist.common.ApiResponse;
import com.cyberheist.leaderboard.dto.LeaderboardResponse;
import com.cyberheist.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Player leaderboards.
 *
 * <p>Every board is a read over the caller's own authenticated identity: the
 * response always includes where the caller themselves stands, and no board
 * can be aimed at another player — there is no user id parameter anywhere.
 */
@RestController
@RequestMapping("/api/v1/player/leaderboards")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final CurrentUser currentUser;

    public LeaderboardController(LeaderboardService leaderboardService, CurrentUser currentUser) {
        this.leaderboardService = leaderboardService;
        this.currentUser = currentUser;
    }

    /** One board ({@code level}, {@code coins}, {@code bosses}, {@code achievements}) with the caller's rank. */
    @GetMapping("/{board}")
    public ApiResponse<LeaderboardResponse> leaderboard(@PathVariable String board) {
        return ApiResponse.of(leaderboardService.leaderboard(board, currentUser.requireId()));
    }
}
