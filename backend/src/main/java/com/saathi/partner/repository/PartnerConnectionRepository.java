package com.saathi.partner.repository;

import com.saathi.common.enums.PartnerStatus;
import com.saathi.partner.entity.PartnerConnection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PartnerConnectionRepository extends JpaRepository<PartnerConnection, UUID> {

    List<PartnerConnection> findByUserIdAndStatusOrderByEstablishedAtDesc(UUID userId, PartnerStatus status);

    Optional<PartnerConnection> findByUserIdAndPartnerId(UUID userId, UUID partnerId);

    Optional<PartnerConnection> findByUserIdAndPartnerIdAndStatus(UUID userId, UUID partnerId, PartnerStatus status);

    Optional<PartnerConnection> findFirstByUserIdAndPartnerId(UUID userId, UUID partnerId);

    boolean existsByUserIdAndPartnerIdAndStatus(UUID userId, UUID partnerId, PartnerStatus status);
}
