package com.cyberheist.puzzle;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PuzzleAttemptRepository extends JpaRepository<PuzzleAttempt, UUID> {

    /**
     * Every puzzle ever generated for one player on one mission, oldest first.
     *
     * <p>Used to invalidate a superseded puzzle when a mission is restarted and
     * to derive the next attempt number.
     */
    List<PuzzleAttempt> findByUserIdAndMissionIdOrderByAttemptNumberAsc(UUID userId, UUID missionId);

    /** Reads a puzzle by its public id, taking no lock. */
    Optional<PuzzleAttempt> findByPuzzleId(UUID puzzleId);

    /**
     * Loads a puzzle for update, serialising concurrent submissions.
     *
     * <p>The pessimistic write lock is what makes the single-submission rule hold
     * under concurrency: two simultaneous submissions run one after the other,
     * so the second observes {@code SUCCEEDED} and awards nothing.
     *
     * <p>Callers take it in the application's one global order - player profile,
     * then mission progress or boss encounter, then puzzle attempt - so a start
     * racing a submission over the same mission cannot deadlock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from PuzzleAttempt a where a.puzzleId = :puzzleId")
    Optional<PuzzleAttempt> findByPuzzleIdForUpdate(@Param("puzzleId") UUID puzzleId);

    /**
     * Rewrites a puzzle's window, leaving its state alone.
     *
     * <p>Exists so a test can place the window in the past and exercise the
     * expiry path without waiting real minutes, and without flipping the puzzle
     * to EXPIRED first - which would take a different branch and prove nothing
     * about how a live puzzle's clock is read. Production code never calls this.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update PuzzleAttempt a set a.startedAt = :startedAt, a.expiresAt = :expiresAt "
            + "where a.puzzleId = :puzzleId")
    int rewindow(@Param("puzzleId") UUID puzzleId,
                 @Param("startedAt") Instant startedAt,
                 @Param("expiresAt") Instant expiresAt);

    /**
     * The live puzzle for a phase of a boss encounter.
     *
     * <p>Keyed on (encounter, stage) rather than on the attempt number alone, so
     * a boss puzzle can never be mistaken for a mission attempt.
     */
    Optional<PuzzleAttempt> findByBossEncounterIdAndAttemptNumber(UUID bossEncounterId, int stageNumber);

    /** Every puzzle generated for one encounter, in stage order. */
    List<PuzzleAttempt> findByBossEncounterIdOrderByAttemptNumberAsc(UUID bossEncounterId);

    /** Both sides' puzzles for a duel (at most one per player). */
    List<PuzzleAttempt> findByDuelId(UUID duelId);

    /**
     * Expires any still-open boss puzzle for an encounter.
     *
     * <p>Called when an encounter ends without the current phase being answered,
     * so a puzzle can never outlive the fight that issued it.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update PuzzleAttempt a set a.status = 'EXPIRED', a.submittedAt = :now "
            + "where a.bossEncounterId = :encounterId and a.status = 'ACTIVE'")
    int expireOpenBossPuzzles(@Param("encounterId") UUID encounterId, @Param("now") Instant now);

    /**
     * Puzzles this player has solved, in total, mission puzzles only.
     *
     * <p>Added by Phase 7. Two filters are load-bearing and both are easy to get
     * wrong. The status must be {@code SUCCEEDED}, because a row exists for every
     * attempt ever issued and counting them all would count abandoned puzzles as
     * solves. And {@code missionId is not null} excludes boss phases, which share
     * this table since Phase 6 and would otherwise be counted as mission puzzles -
     * inflating a player's puzzle total by however many bosses they have fought.
     */
    @Query("select count(a) from PuzzleAttempt a where a.userId = :userId "
            + "and a.status = 'SUCCEEDED' and a.missionId is not null")
    long countSolvedMissionPuzzles(@Param("userId") UUID userId);

    /** As above, narrowed to one puzzle family. */
    @Query("select count(a) from PuzzleAttempt a where a.userId = :userId "
            + "and a.status = 'SUCCEEDED' and a.missionId is not null "
            + "and a.puzzleType = :puzzleType")
    long countSolvedMissionPuzzlesOfType(@Param("userId") UUID userId,
                                         @Param("puzzleType") PuzzleType puzzleType);

    /**
     * Distinct families with at least one solved mission puzzle (Phase 73).
     * Same two load-bearing filters as the totals above; the distinct
     * count is what the Every Family capstone measures.
     */
    @Query("select count(distinct a.puzzleType) from PuzzleAttempt a where a.userId = :userId "
            + "and a.status = 'SUCCEEDED' and a.missionId is not null")
    long countDistinctSolvedMissionFamilies(@Param("userId") UUID userId);

    /**
     * Every submitted mission puzzle this player has answered, oldest first
     * (Phase 123 mastery derivation). Expired attempts are included here and
     * filtered by the caller: an expiry measures the clock, not knowledge.
     */
    @Query("select a from PuzzleAttempt a where a.userId = :userId "
            + "and a.missionId is not null and a.submittedAt is not null "
            + "order by a.submittedAt asc")
    List<PuzzleAttempt> findSubmittedMissionAttempts(@Param("userId") UUID userId);
}
