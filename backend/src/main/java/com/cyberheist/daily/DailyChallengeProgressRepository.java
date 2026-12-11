package com.cyberheist.daily;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * A player's progress toward today's objectives.
 *
 * <p>Every query scopes rows to a caller-supplied user id, and the only callers are
 * services acting for the authenticated player, so no controller can read another
 * player's progress even by accident.
 */
public interface DailyChallengeProgressRepository extends JpaRepository<DailyChallengeProgress, UUID> {

    List<DailyChallengeProgress> findByUserId(UUID userId);

    long countByUserIdAndCompletedTrue(UUID userId);

    /**
     * Completed prestige-tier-3 objectives grouped by business date
     * (date, distinct-objective count) - the perfect-prestige-day derivation
     * (Phase 39). Dates with fewer rows than the day's full set simply do
     * not reach the bar when the caller counts them.
     */
    @Query("select c.challengeDate, count(distinct p.dailyChallengeId) "
            + "from DailyChallengeProgress p, DailyChallenge c "
            + "where p.dailyChallengeId = c.id and p.userId = :userId "
            + "and p.prestigeLevel = 3 and p.completed = true "
            + "group by c.challengeDate")
    List<Object[]> countCompletedTier3ByDate(@Param("userId") UUID userId);
}
