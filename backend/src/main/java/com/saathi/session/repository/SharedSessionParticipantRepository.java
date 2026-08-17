package com.saathi.session.repository;

import com.saathi.common.enums.ParticipantStatus;
import com.saathi.session.entity.SharedSessionParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SharedSessionParticipantRepository extends JpaRepository<SharedSessionParticipant, UUID> {

    List<SharedSessionParticipant> findBySharedStudySessionId(UUID sharedStudySessionId);

    List<SharedSessionParticipant> findByUserId(UUID userId);

    Optional<SharedSessionParticipant> findBySharedStudySessionIdAndUserId(UUID sharedStudySessionId, UUID userId);

    boolean existsBySharedStudySessionIdAndUserIdAndStatus(UUID sharedStudySessionId, UUID userId, ParticipantStatus status);

    List<SharedSessionParticipant> findByUserIdAndStatusIn(UUID userId, List<ParticipantStatus> statuses);

    @Query("SELECT p FROM SharedSessionParticipant p WHERE p.user.id = :userId AND p.joinedAt >= :start AND p.joinedAt < :end")
    List<SharedSessionParticipant> findByUserIdAndJoinedAtBetween(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);
}
