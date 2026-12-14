package com.cyberheist.liveroom;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LiveRoomRepository extends JpaRepository<LiveRoom, UUID> {

    Optional<LiveRoom> findByCode(String code);

    boolean existsByCode(String code);

    /**
     * Loads a room for update, serialising question advances and the
     * finish/awards transition across concurrent submissions.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LiveRoom r where r.code = :code")
    Optional<LiveRoom> findByCodeForUpdate(@Param("code") String code);
}
