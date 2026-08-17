package com.saathi.partner.repository;

import com.saathi.common.enums.RequestStatus;
import com.saathi.partner.entity.PartnerRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PartnerRequestRepository extends JpaRepository<PartnerRequest, UUID> {

    List<PartnerRequest> findByReceiverIdAndStatusOrderByCreatedAtDesc(UUID receiverId, RequestStatus status);

    List<PartnerRequest> findBySenderIdAndStatusOrderByCreatedAtDesc(UUID senderId, RequestStatus status);

    Optional<PartnerRequest> findFirstBySenderIdAndReceiverIdAndStatus(UUID senderId, UUID receiverId, RequestStatus status);

    @Query("SELECT r FROM PartnerRequest r WHERE ((r.sender.id = :user1 AND r.receiver.id = :user2) OR (r.sender.id = :user2 AND r.receiver.id = :user1)) AND r.status = :status")
    Optional<PartnerRequest> findPendingBetweenUsers(@Param("user1") UUID user1, @Param("user2") UUID user2, @Param("status") RequestStatus status);
}
