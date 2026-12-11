package com.cyberheist.duel;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DuelRepository extends JpaRepository<Duel, UUID> {

    /** Loads a duel for update, serialising every transition on it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Duel d where d.id = :id")
    Optional<Duel> findByIdForUpdate(@Param("id") UUID id);

    /** The caller's duels (either seat), newest first. */
    List<Duel> findByChallengerIdOrOpponentIdOrderByCreatedAtDesc(UUID challengerId, UUID opponentId, Pageable pageable);

    /** Is there already an open duel between this pair, in either direction? */
    @Query("select count(d) from Duel d where d.status in "
            + "(com.cyberheist.duel.DuelStatus.PENDING, com.cyberheist.duel.DuelStatus.ACTIVE) "
            + "and ((d.challengerId = :a and d.opponentId = :b) or (d.challengerId = :b and d.opponentId = :a))")
    long countOpenBetween(@Param("a") UUID a, @Param("b") UUID b);

    /**
     * Every decided duel between a pair, either direction, newest first
     * (head-to-head derivation, Phase 25). Outcome time breaks ties via
     * creation order so same-instant meetings stay deterministic.
     */
    @Query("select d from Duel d where d.status in "
            + "(com.cyberheist.duel.DuelStatus.COMPLETED, com.cyberheist.duel.DuelStatus.EXPIRED) "
            + "and ((d.challengerId = :a and d.opponentId = :b) or (d.challengerId = :b and d.opponentId = :a)) "
            + "order by d.completedAt desc, d.createdAt desc")
    List<Duel> findDecidedBetween(@Param("a") UUID a, @Param("b") UUID b);

    /** Lifetime wins for the DUELS_WON milestone derivation. */
    long countByWinnerIdAndStatus(UUID winnerId, DuelStatus status);
}
