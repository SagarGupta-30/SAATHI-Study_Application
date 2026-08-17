package com.saathi.analytics.repository;

import com.saathi.analytics.entity.StudyStreak;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudyStreakRepository extends JpaRepository<StudyStreak, UUID> {
    Optional<StudyStreak> findByUserId(UUID userId);
}
