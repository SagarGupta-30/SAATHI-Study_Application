package com.saathi.user.service;

import com.saathi.user.dto.UserProfileResponse;
import com.saathi.user.dto.UserProfileUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;

    public UserService(UserRepository userRepository, UserPrivacySettingsRepository privacySettingsRepository) {
        this.userRepository = userRepository;
        this.privacySettingsRepository = privacySettingsRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(User authenticatedUser) {
        User user = userRepository.findById(authenticatedUser.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(user.getId()).orElse(null);
        return UserProfileResponse.fromEntity(user, privacy);
    }

    @Transactional
    public UserProfileResponse updateProfile(User authenticatedUser, UserProfileUpdateRequest request) {
        User user = userRepository.findById(authenticatedUser.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setDisplayName(request.getDisplayName().trim());

        if (request.getInstitution() != null) {
            user.setInstitution(request.getInstitution().trim());
        }
        if (request.getTimezone() != null && !request.getTimezone().isBlank()) {
            user.setTimezone(request.getTimezone().trim());
        }

        User updatedUser = userRepository.save(user);

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(updatedUser.getId())
                .orElseGet(() -> privacySettingsRepository.save(new UserPrivacySettings(updatedUser)));

        return UserProfileResponse.fromEntity(updatedUser, privacy);
    }
}
