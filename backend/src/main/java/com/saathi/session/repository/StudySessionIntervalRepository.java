package com.saathi.session.repository;

import com.saathi.session.entity.StudySessionInterval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StudySessionIntervalRepository extends JpaRepository<StudySessionInterval, UUID> {

    List<StudySessionInterval> findBySessionIdOrderByStartedAtAsc(UUID sessionId);
}
