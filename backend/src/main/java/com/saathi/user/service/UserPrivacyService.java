package com.saathi.user.service;

import com.saathi.user.dto.UserPrivacySettingsDto;
import com.saathi.user.dto.UserPrivacySettingsUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserPrivacyService {

    private final UserRepository userRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;

    public UserPrivacyService(UserRepository userRepository, UserPrivacySettingsRepository privacySettingsRepository) {
        this.userRepository = userRepository;
        this.privacySettingsRepository = privacySettingsRepository;
    }

    @Transactional(readOnly = true)
    public UserPrivacySettingsDto getPrivacySettings(User authenticatedUser) {
        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(authenticatedUser.getId())
                .orElseGet(() -> {
                    User user = userRepository.findById(authenticatedUser.getId())
                            .orElseThrow(() -> new IllegalArgumentException("User not found"));
                    return privacySettingsRepository.save(new UserPrivacySettings(user));
                });

        return UserPrivacySettingsDto.fromEntity(privacy);
    }

    @Transactional
    public UserPrivacySettingsDto updatePrivacySettings(User authenticatedUser, UserPrivacySettingsUpdateRequest request) {
        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(authenticatedUser.getId())
                .orElseGet(() -> {
                    User user = userRepository.findById(authenticatedUser.getId())
                            .orElseThrow(() -> new IllegalArgumentException("User not found"));
                    return new UserPrivacySettings(user);
                });

        if (request.getScheduleVisibility() != null) {
            privacy.setScheduleVisibility(request.getScheduleVisibility());
        }
        if (request.getSessionVisibility() != null) {
            privacy.setSessionVisibility(request.getSessionVisibility());
        }
        if (request.getStatsVisibility() != null) {
            privacy.setStatsVisibility(request.getStatsVisibility());
        }

        UserPrivacySettings saved = privacySettingsRepository.save(privacy);
        return UserPrivacySettingsDto.fromEntity(saved);
    }
}
