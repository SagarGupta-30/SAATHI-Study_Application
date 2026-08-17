package com.saathi.chat.repository;

import com.saathi.chat.entity.Encouragement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EncouragementRepository extends JpaRepository<Encouragement, UUID> {
    List<Encouragement> findByReceiverIdOrderByCreatedAtDesc(UUID receiverId);
}
