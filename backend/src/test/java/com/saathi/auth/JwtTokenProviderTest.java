package com.saathi.auth;

import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private User testUser;

    @BeforeEach
    void setUp() {
        String testSecret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
        tokenProvider = new JwtTokenProvider(testSecret, 900000);

        testUser = new User("jwtuser@example.com", "hash", "JWT", "User", "JwtUser");
        testUser.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Generate and Validate Valid JWT Token")
    void testGenerateAndValidateToken() {
        String token = tokenProvider.generateAccessToken(testUser);

        assertNotNull(token);
        assertTrue(tokenProvider.validateToken(token));
        assertEquals(testUser.getId(), tokenProvider.getUserIdFromToken(token));
        assertEquals(testUser.getEmail(), tokenProvider.getEmailFromToken(token));
        assertEquals(testUser.getRole().name(), tokenProvider.getRoleFromToken(token));
    }

    @Test
    @DisplayName("Reject Tampered or Invalid Token")
    void testInvalidTokenRejection() {
        String token = tokenProvider.generateAccessToken(testUser);
        String tamperedToken = token + "invalid";

        assertFalse(tokenProvider.validateToken(tamperedToken));
        assertFalse(tokenProvider.validateToken("not.a.jwt.token"));
    }

    @Test
    @DisplayName("Reject Expired JWT Token")
    void testExpiredTokenRejection() {
        String testSecret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
        // Create token provider with 1 millisecond expiration
        JwtTokenProvider shortLivedProvider = new JwtTokenProvider(testSecret, 1);
        String token = shortLivedProvider.generateAccessToken(testUser);

        try {
            Thread.sleep(10);
        } catch (InterruptedException ignored) {}

        assertFalse(shortLivedProvider.validateToken(token));
    }
}
