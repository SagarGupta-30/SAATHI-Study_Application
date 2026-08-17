package com.saathi.goal.repository;

import com.saathi.goal.entity.SharedGoalParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SharedGoalParticipantRepository extends JpaRepository<SharedGoalParticipant, UUID> {
    List<SharedGoalParticipant> findByGoalId(UUID goalId);
    List<SharedGoalParticipant> findByUserId(UUID userId);
}
