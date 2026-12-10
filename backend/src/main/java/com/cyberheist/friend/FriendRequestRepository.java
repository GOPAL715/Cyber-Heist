package com.cyberheist.friend;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, UUID> {

    Optional<FriendRequest> findByRequesterIdAndAddresseeId(UUID requesterId, UUID addresseeId);

    List<FriendRequest> findByAddresseeIdAndStatusOrderByCreatedAtDesc(UUID addresseeId, FriendRequestStatus status);

    List<FriendRequest> findByRequesterIdAndStatusOrderByCreatedAtDesc(UUID requesterId, FriendRequestStatus status);

    /** Every accepted row touching this player, in either direction. */
    @Query("select fr from FriendRequest fr where fr.status = com.cyberheist.friend.FriendRequestStatus.ACCEPTED "
            + "and (fr.requesterId = :userId or fr.addresseeId = :userId)")
    List<FriendRequest> findAcceptedFor(@Param("userId") UUID userId);

    /** The accepted row for a pair, in whichever direction it was created. */
    @Query("select fr from FriendRequest fr where fr.status = com.cyberheist.friend.FriendRequestStatus.ACCEPTED "
            + "and ((fr.requesterId = :a and fr.addresseeId = :b) or (fr.requesterId = :b and fr.addresseeId = :a))")
    Optional<FriendRequest> findAcceptedBetween(@Param("a") UUID a, @Param("b") UUID b);
}
