package com.saathi.auth.service;

import com.saathi.auth.dto.AuthResponse;
import com.saathi.auth.dto.LoginRequest;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.entity.RefreshToken;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.user.dto.UserDto;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    public static final String REFRESH_COOKIE_NAME = "saathi_refresh_token";

    private final UserRepository userRepository;
    private final UserPrivacySettingsRepository userPrivacySettingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AuthService(
            UserRepository userRepository,
            UserPrivacySettingsRepository userPrivacySettingsRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            @Value("${saathi.cookie.secure:false}") boolean cookieSecure,
            @Value("${saathi.cookie.same-site:Lax}") String cookieSameSite) {
        this.userRepository = userRepository;
        this.userPrivacySettingsRepository = userPrivacySettingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("User with this email already exists");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(
                normalizedEmail,
                encodedPassword,
                request.getFirstName().trim(),
                request.getLastName().trim(),
                request.getDisplayName().trim()
        );
        if (request.getInstitution() != null && !request.getInstitution().isBlank()) {
            user.setInstitution(request.getInstitution().trim());
        }
        if (request.getTimezone() != null && !request.getTimezone().isBlank()) {
            user.setTimezone(request.getTimezone().trim());
        }

        User savedUser = userRepository.save(user);

        // Create associated privacy settings record
        UserPrivacySettings privacySettings = new UserPrivacySettings(savedUser);
        userPrivacySettingsRepository.save(privacySettings);

        return UserDto.fromEntity(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);

        if (userOpt.isEmpty() || !passwordEncoder.matches(request.getPassword(), userOpt.get().getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        User user = userOpt.get();
        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String rawRefreshToken = refreshTokenService.createRefreshToken(user);

        addRefreshTokenCookie(response, rawRefreshToken, (int) (refreshTokenService.getRefreshTokenExpirationMs() / 1000));

        return new AuthResponse(
                accessToken,
                jwtTokenProvider.getAccessTokenExpirationMs() / 1000,
                UserDto.fromEntity(user)
        );
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken, HttpServletResponse response) {
        Optional<RefreshToken> tokenOpt = refreshTokenService.findValidToken(rawRefreshToken);
        if (tokenOpt.isEmpty()) {
            clearRefreshTokenCookie(response);
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }

        User user = tokenOpt.get().getUser();
        String newAccessToken = jwtTokenProvider.generateAccessToken(user);

        return new AuthResponse(
                newAccessToken,
                jwtTokenProvider.getAccessTokenExpirationMs() / 1000,
                UserDto.fromEntity(user)
        );
    }

    @Transactional
    public void logout(String rawRefreshToken, HttpServletResponse response) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenService.revokeToken(rawRefreshToken);
        }
        clearRefreshTokenCookie(response);
    }

    private void addRefreshTokenCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        Cookie cookie = new Cookie(REFRESH_COOKIE_NAME, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(maxAgeSeconds);
        response.addCookie(cookie);

        // Add SameSite attribute via header if supported
        String cookieHeader = String.format("%s=%s; Max-Age=%d; Path=/api/auth; HttpOnly; SameSite=%s%s",
                REFRESH_COOKIE_NAME, token, maxAgeSeconds, cookieSameSite, cookieSecure ? "; Secure" : "");
        response.setHeader("Set-Cookie", cookieHeader);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(REFRESH_COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        String cookieHeader = String.format("%s=; Max-Age=0; Path=/api/auth; HttpOnly; SameSite=%s%s",
                REFRESH_COOKIE_NAME, cookieSameSite, cookieSecure ? "; Secure" : "");
        response.setHeader("Set-Cookie", cookieHeader);
    }
}
