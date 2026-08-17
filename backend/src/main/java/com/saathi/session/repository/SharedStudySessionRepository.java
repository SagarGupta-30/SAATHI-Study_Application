package com.saathi.session.repository;

import com.saathi.common.enums.SharedSessionState;
import com.saathi.session.entity.SharedStudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SharedStudySessionRepository extends JpaRepository<SharedStudySession, UUID> {

    List<SharedStudySession> findByHostId(UUID hostId);

    List<SharedStudySession> findBySessionState(SharedSessionState sessionState);

    Optional<SharedStudySession> findFirstByHostIdAndSessionStateIn(UUID hostId, List<SharedSessionState> states);

    @Query("SELECT s FROM SharedStudySession s JOIN SharedSessionParticipant p ON p.sharedStudySession.id = s.id WHERE p.user.id = :userId AND s.sessionState IN :states")
    List<SharedStudySession> findByParticipantUserIdAndSessionStateIn(@Param("userId") UUID userId, @Param("states") List<SharedSessionState> states);
}
