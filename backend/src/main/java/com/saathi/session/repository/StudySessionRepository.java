package com.saathi.session.repository;

import com.saathi.common.enums.SessionStatus;
import com.saathi.session.entity.StudySession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudySessionRepository extends JpaRepository<StudySession, UUID> {

    @Query("SELECT s FROM StudySession s WHERE s.user.id = :userId AND s.status IN :statuses")
    Optional<StudySession> findFirstByUserIdAndStatusIn(@Param("userId") UUID userId, @Param("statuses") List<SessionStatus> statuses);

    Page<StudySession> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<StudySession> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, SessionStatus status, Pageable pageable);

    Page<StudySession> findByUserIdAndSubjectIdOrderByCreatedAtDesc(UUID userId, UUID subjectId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(s.actualDurationSeconds), 0) FROM StudySession s WHERE s.user.id = :userId AND s.status = 'COMPLETED' AND s.completedAt >= :since")
    int sumActualDurationSecondsByUserAndCompletedAtAfter(@Param("userId") UUID userId, @Param("since") Instant since);

    @Query("SELECT COUNT(s) FROM StudySession s WHERE s.user.id = :userId AND s.status = 'COMPLETED' AND s.completedAt >= :since")
    int countCompletedSessionsByUserAndCompletedAtAfter(@Param("userId") UUID userId, @Param("since") Instant since);

    List<StudySession> findByUserIdAndDailyScheduleId(UUID userId, UUID dailyScheduleId);

    @Query("SELECT s FROM StudySession s WHERE s.user.id = :userId AND s.status = 'COMPLETED' AND s.startedAt >= :start AND s.startedAt < :end")
    List<StudySession> findCompletedSessionsForDateRange(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT s FROM StudySession s WHERE s.user.id = :userId AND s.startedAt >= :start AND s.startedAt < :end ORDER BY s.startedAt ASC")
    List<StudySession> findByUserIdAndStartedAtBetween(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT s FROM StudySession s WHERE s.user.id = :userId AND (s.status = 'COMPLETED' OR s.actualDurationSeconds > 0) ORDER BY s.startedAt ASC")
    List<StudySession> findAllQualifyingStudySessions(@Param("userId") UUID userId);

    @Query("SELECT COALESCE(SUM(s.actualDurationSeconds), 0) FROM StudySession s WHERE s.user.id = :userId AND s.status = 'COMPLETED' AND s.completedAt >= :start AND s.completedAt < :end")
    int sumActualDurationByUserIdAndCompletedAtBetween(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);
}
