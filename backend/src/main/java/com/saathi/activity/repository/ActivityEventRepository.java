package com.saathi.activity.repository;

import com.saathi.activity.entity.ActivityEvent;
import com.saathi.common.enums.ActivityEventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {

    Page<ActivityEvent> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<ActivityEvent> findByUserIdAndEventTypeOrderByCreatedAtDesc(UUID userId, ActivityEventType eventType, Pageable pageable);

    Page<ActivityEvent> findByUserIdAndCreatedAtBetweenOrderByCreatedAtDesc(UUID userId, Instant start, Instant end, Pageable pageable);

    List<ActivityEvent> findTop5ByUserIdOrderByCreatedAtDesc(UUID userId);

    List<ActivityEvent> findTop10ByUserIdOrderByCreatedAtDesc(UUID userId);

    boolean existsByUserIdAndEventTypeAndEntityId(UUID userId, ActivityEventType eventType, UUID entityId);

    boolean existsByUserIdAndEventTypeAndMetadata(UUID userId, ActivityEventType eventType, String metadata);
}
