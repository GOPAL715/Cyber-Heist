package com.cyberheist.tournament;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Closed tournament seasons. Presence of a row is what freezes a season's prizes. */
public interface TournamentSettlementRepository extends JpaRepository<TournamentSettlement, UUID> {

    boolean existsBySeasonStart(LocalDate seasonStart);

    Optional<TournamentSettlement> findBySeasonStart(LocalDate seasonStart);
}
