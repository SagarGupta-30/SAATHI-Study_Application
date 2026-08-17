package com.saathi.reminder.repository;

import com.saathi.reminder.entity.UserReminderPreferences;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserReminderPreferencesRepository extends JpaRepository<UserReminderPreferences, UUID> {
    Optional<UserReminderPreferences> findByUserId(UUID userId);
}
