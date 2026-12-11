package com.cyberheist.duel.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * One pair's duel history from the caller's side (Phase 25).
 *
 * <p>Derived live from the decided duels between the two players - the
 * same rows tournament standings and the DUELS_WON milestones read - so
 * the record can never drift from matches actually played. {@code wins}/
 * {@code losses} are the caller's; {@code streakType} is the newest
 * outcome (WIN, LOSS or DRAW, or NONE with no decided meetings) and
 * {@code streakCount} how many consecutive meetings share it, newest
 * first. {@code lastMeeting} is null until the pair has a decided duel.
 * {@code seasons} (Phase 33) splits the same record by tournament season
 * week, newest first - the pair's form week over week.
 */
public record HeadToHeadResponse(
        UUID opponentId,
        String opponentUsername,
        long played,
        long wins,
        long losses,
        long draws,
        double winRate,
        String streakType,
        long streakCount,
        Meeting lastMeeting,
        List<Meeting> recentMeetings,
        List<SeasonSplit> seasons
) {

    /** The caller's record within one tournament season week (Phase 33). */
    public record SeasonSplit(
            LocalDate seasonStart,
            long played,
            long wins,
            long losses,
            long draws
    ) {
    }

    /** One decided meeting, newest first in lists. Winner is null for a draw. */
    public record Meeting(
            UUID duelId,
            Instant completedAt,
            String winnerUsername,
            String puzzleType,
            String difficulty,
            String status
    ) {
    }
}
