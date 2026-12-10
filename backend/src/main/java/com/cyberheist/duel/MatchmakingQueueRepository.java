package com.cyberheist.duel;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchmakingQueueRepository extends JpaRepository<MatchmakingEntry, UUID> {

    /** Locks the caller's own queue row, serialising their enter/poll/cancel. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MatchmakingEntry e where e.userId = :userId")
    Optional<MatchmakingEntry> findByUserIdForUpdate(@Param("userId") UUID userId);

    Optional<MatchmakingEntry> findByUserId(UUID userId);

    /**
     * The longest-waiting other player searching on exactly these terms,
     * locked for update so two simultaneous searches cannot both claim the
     * same waiter: the second blocks, then re-reads the row as MATCHED and
     * keeps waiting (or matches the next waiter behind them on its poll).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from MatchmakingEntry e where e.status = com.cyberheist.duel.MatchmakingStatus.WAITING "
            + "and e.userId <> :userId and e.puzzleType = :puzzleType and e.difficulty = :difficulty "
            + "and e.createdAt > :cutoff order by e.createdAt asc")
    List<MatchmakingEntry> findWaitingCandidates(@Param("userId") UUID userId,
                                                 @Param("puzzleType") PuzzleType puzzleType,
                                                 @Param("difficulty") MissionDifficulty difficulty,
                                                 @Param("cutoff") Instant cutoff,
                                                 Pageable pageable);
}
