package com.cyberheist.tournament;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Prizes paid per season. The unique constraints behind these queries are the exactly-once guarantee. */
public interface TournamentPrizeAwardRepository extends JpaRepository<TournamentPrizeAward, UUID> {

    List<TournamentPrizeAward> findBySeasonStartOrderByPrizeRankAsc(LocalDate seasonStart);

    boolean existsBySeasonStartAndUserId(LocalDate seasonStart, UUID userId);

    List<TournamentPrizeAward> findByUserIdOrderBySeasonStartDesc(UUID userId);
}
