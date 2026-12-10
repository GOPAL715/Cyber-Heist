package com.cyberheist.tournament;

import com.cyberheist.common.ApiResponse;
import com.cyberheist.security.CurrentUser;
import com.cyberheist.tournament.dto.TournamentHistoryEntryResponse;
import com.cyberheist.tournament.dto.TournamentSeasonResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Weekly tournament seasons (Phase 18).
 *
 * <p>Every response is resolved against the caller's own identity: the
 * standings always carry the caller's own row (or their absence from the
 * season). Reading a past season settles it - lazily, exactly once - so
 * the prizes a finished week paid are part of its final standings.
 */
@RestController
@RequestMapping("/api/v1/player/tournaments")
public class TournamentController {

    private final TournamentService tournamentService;
    private final CurrentUser currentUser;

    public TournamentController(TournamentService tournamentService, CurrentUser currentUser) {
        this.tournamentService = tournamentService;
        this.currentUser = currentUser;
    }

    /** The live season, with ended seasons settled behind it. */
    @GetMapping("/current")
    public ApiResponse<TournamentSeasonResponse> current() {
        return ApiResponse.of(tournamentService.currentSeason(currentUser.requireId()));
    }

    /** The caller's own season-by-season history, newest first (Phase 22). */
    @GetMapping("/mine/history")
    public ApiResponse<List<TournamentHistoryEntryResponse>> history() {
        return ApiResponse.of(tournamentService.history(currentUser.requireId()));
    }

    /** One season by its Monday (ISO date), past or current. */
    @GetMapping("/{seasonStart}")
    public ApiResponse<TournamentSeasonResponse> season(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate seasonStart) {
        return ApiResponse.of(tournamentService.season(seasonStart, currentUser.requireId()));
    }
}
