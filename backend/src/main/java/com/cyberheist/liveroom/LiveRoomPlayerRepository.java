package com.cyberheist.liveroom;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveRoomPlayerRepository extends JpaRepository<LiveRoomPlayer, UUID> {

    Optional<LiveRoomPlayer> findByRoomIdAndUserId(UUID roomId, UUID userId);

    List<LiveRoomPlayer> findByRoomIdOrderByPointsDescCorrectCountDescDisplayNameAsc(UUID roomId);

    long countByRoomId(UUID roomId);
}
