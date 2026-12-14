package com.cyberheist.liveroom;

import com.cyberheist.common.ApiResponse;
import com.cyberheist.liveroom.dto.CreateLiveRoomRequest;
import com.cyberheist.liveroom.dto.JoinLiveRoomRequest;
import com.cyberheist.liveroom.dto.LiveRoomResponse;
import com.cyberheist.liveroom.dto.SubmitLiveRoomAnswerRequest;
import com.cyberheist.liveroom.dto.SubmitLiveRoomResult;
import com.cyberheist.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Live-room endpoints (Phase 124). The caller is always resolved
 * from the security context; knowing the six-character code is the
 * only join credential, and the challenge being raced is never
 * sent with its answer.
 */
@RestController
@RequestMapping("/api/v1/live-rooms")
public class LiveRoomController {

    private final LiveRoomService service;
    private final CurrentUser currentUser;

    public LiveRoomController(LiveRoomService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ApiResponse<LiveRoomResponse> create(@RequestBody CreateLiveRoomRequest request) {
        return ApiResponse.of(service.create(currentUser.requireId(), request), "Live room created");
    }

    @PostMapping("/join")
    public ApiResponse<LiveRoomResponse> join(@RequestBody JoinLiveRoomRequest request) {
        return ApiResponse.of(service.join(currentUser.requireId(), request.code()), "Joined live room");
    }

    @GetMapping("/{code}")
    public ApiResponse<LiveRoomResponse> view(@PathVariable String code) {
        return ApiResponse.of(service.view(currentUser.requireId(), code));
    }

    @PostMapping("/{code}/start")
    public ApiResponse<LiveRoomResponse> start(@PathVariable String code) {
        return ApiResponse.of(service.start(currentUser.requireId(), code), "Live room started");
    }

    @PostMapping("/{code}/submit")
    public ApiResponse<SubmitLiveRoomResult> submit(@PathVariable String code,
                                                    @RequestBody SubmitLiveRoomAnswerRequest request) {
        return ApiResponse.of(service.submit(currentUser.requireId(), code, request.answer()), "Answer recorded");
    }

    @PostMapping("/{code}/finish")
    public ApiResponse<LiveRoomResponse> finish(@PathVariable String code) {
        return ApiResponse.of(service.finish(currentUser.requireId(), code), "Live room finished");
    }
}
