package com.cyberheist.tournament;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Prizes paid per season. The unique constraints behind these queries are the exactly-once guarantee. */
public interface TournamentPrizeAwardRepository extends JpaRepository<TournamentPrizeAward, UUID> {

    List<TournamentPrizeAward> findBySeasonStartOrderByPrizeRankAsc(LocalDate seasonStart);

    boolean existsBySeasonStartAndUserId(LocalDate seasonStart, UUID userId);

    List<TournamentPrizeAward> findByUserIdOrderBySeasonStartDesc(UUID userId);

    /** Seasons this player won outright (prize rank 1) - the champion-title derivation. */
    long countByUserIdAndPrizeRank(UUID userId, int prizeRank);

    /** Has this player ever taken one of the given prize ranks (podium derivation)? */
    boolean existsByUserIdAndPrizeRankIn(UUID userId, Collection<Integer> prizeRanks);
}
