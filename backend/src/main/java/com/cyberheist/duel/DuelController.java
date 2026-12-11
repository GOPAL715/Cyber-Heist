package com.cyberheist.duel;

import com.cyberheist.common.ApiResponse;
import com.cyberheist.duel.dto.CreateDuelRequest;
import com.cyberheist.duel.dto.MatchmakingRequest;
import com.cyberheist.duel.dto.MatchmakingStatusResponse;
import com.cyberheist.duel.dto.DuelPlayResponse;
import com.cyberheist.duel.dto.DuelResponse;
import com.cyberheist.duel.dto.DuelSubmitRequest;
import com.cyberheist.duel.dto.DuelSubmitResponse;
import com.cyberheist.duel.dto.HeadToHeadResponse;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * Async duel endpoints. Creation states the opponent and the race terms
 * (both server-validated: the opponent must be an accepted friend);
 * submission states only a puzzle id and an answer. Everything else —
 * seeds, windows, elapsed times, the winner, the payout — is decided and
 * reported by the server.
 */
@RestController
@RequestMapping("/api/v1/player/duels")
public class DuelController {

    private final DuelService duelService;
    private final MatchmakingService matchmakingService;
    private final CurrentUser currentUser;

    public DuelController(DuelService duelService, MatchmakingService matchmakingService, CurrentUser currentUser) {
        this.duelService = duelService;
        this.matchmakingService = matchmakingService;
        this.currentUser = currentUser;
    }

    /** Challenges a friend. */
    @PostMapping
    public ApiResponse<DuelResponse> create(@Valid @RequestBody CreateDuelRequest request) {
        return ApiResponse.of(duelService.create(
                currentUser.requireId(), request.opponentId(), request.puzzleType(), request.difficulty()),
                "Duel challenge sent");
    }

    /** The caller's recent duels in either seat. */
    @GetMapping
    public ApiResponse<List<DuelResponse>> mine() {
        return ApiResponse.of(duelService.mine(currentUser.requireId()));
    }

    /** Enters the random-opponent queue on these terms (or reports the existing match). */
    @PostMapping("/matchmaking")
    public ApiResponse<MatchmakingStatusResponse> enterMatchmaking(@Valid @RequestBody MatchmakingRequest request) {
        return ApiResponse.of(matchmakingService.enter(
                currentUser.requireId(), request.puzzleType(), request.difficulty()), "Matchmaking updated");
    }

    /** Polls the caller's queue state; a match may complete the duel as a side effect. */
    @GetMapping("/matchmaking")
    public ApiResponse<MatchmakingStatusResponse> pollMatchmaking() {
        return ApiResponse.of(matchmakingService.poll(currentUser.requireId()));
    }

    /** Leaves the queue. A matched duel cannot be abandoned this way. */
    @DeleteMapping("/matchmaking")
    public ApiResponse<MatchmakingStatusResponse> cancelMatchmaking() {
        return ApiResponse.of(matchmakingService.cancel(currentUser.requireId()), "Matchmaking cancelled");
    }

    /** The caller's head-to-head record against one opponent (Phase 25). */
    @GetMapping("/head-to-head/{opponentId}")
    public ApiResponse<HeadToHeadResponse> headToHead(@PathVariable UUID opponentId) {
        return ApiResponse.of(duelService.headToHead(currentUser.requireId(), opponentId));
    }

    /** One duel with the caller's live puzzle, if they have one. */
    @GetMapping("/{duelId}")
    public ApiResponse<DuelPlayResponse> get(@PathVariable UUID duelId) {
        return ApiResponse.of(duelService.get(currentUser.requireId(), duelId));
    }

    /** Accepts a pending challenge addressed to the caller. */
    @PostMapping("/{duelId}/accept")
    public ApiResponse<DuelResponse> accept(@PathVariable UUID duelId) {
        return ApiResponse.of(duelService.accept(currentUser.requireId(), duelId), "Duel accepted");
    }

    /** Declines a pending challenge addressed to the caller. */
    @PostMapping("/{duelId}/decline")
    public ApiResponse<DuelResponse> decline(@PathVariable UUID duelId) {
        return ApiResponse.of(duelService.decline(currentUser.requireId(), duelId), "Duel declined");
    }

    /** Starts (or re-reads) the caller's side of an active duel. */
    @PostMapping("/{duelId}/start")
    public ApiResponse<DuelPlayResponse> start(@PathVariable UUID duelId) {
        return ApiResponse.of(duelService.start(currentUser.requireId(), duelId));
    }

    /** Submits the caller's answer to their issued puzzle. */
    @PostMapping("/{duelId}/submit")
    public ApiResponse<DuelSubmitResponse> submit(@PathVariable UUID duelId,
                                                  @Valid @RequestBody DuelSubmitRequest request) {
        return ApiResponse.of(duelService.submit(
                currentUser.requireId(), duelId, request.puzzleId(), request.answer()), "Answer submitted");
    }
}
