package com.cyberheist.daily;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
