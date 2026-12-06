package com.careflow.security;

import com.careflow.entity.User;
import com.careflow.security.UserImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.security.Key;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        // Use reflection to create instance with test values
        tokenProvider = new JwtTokenProvider();
        // Set private fields via reflection for testing
        setPrivateField(tokenProvider, "secretKey", "test-secret-key-that-is-at-least-32-chars-long-for-hs256");
        setPrivateField(tokenProvider, "expirationTimeMs", 3600000L); // 1 hour
        setPrivateField(tokenProvider, "refreshExpirationTimeMs", 86400000L); // 24 hours
    }

    @Test
    void generateToken_createsValidJWT() {
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .build();

        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );

        String token = tokenProvider.generateToken(auth);

        assertThat(token).isNotNull();
        assertThat(token).contains(".");
        // Verify it has 3 parts (header.payload.signature)
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void generateRefreshToken_createsValidJWT() {
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );

        String refreshToken = tokenProvider.generateRefreshToken(auth);

        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken).contains(".");
        assertThat(refreshToken.split("\\.")).hasSize(3);
    }

    @Test
    void validateToken_returnsTrue_forValidToken() {
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .build();
        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );
        String token = tokenProvider.generateToken(auth);

        boolean valid = tokenProvider.validateToken(token);

        assertThat(valid).isTrue();
    }

    @Test
    void validateToken_returnsFalse_forInvalidToken() {
        boolean valid = tokenProvider.validateToken("invalid.token.string");

        assertThat(valid).isFalse();
    }

    @Test
    void validateToken_returnsFalse_forExpiredToken() throws Exception {
        // Create a token provider with very short expiration
        JwtTokenProvider shortExpiryProvider = new JwtTokenProvider();
        setPrivateField(shortExpiryProvider, "secretKey", "test-secret-key-that-is-at-least-32-chars-long-for-hs256");
        setPrivateField(shortExpiryProvider, "expirationTimeMs", 1L); // 1ms - expires immediately
        setPrivateField(shortExpiryProvider, "refreshExpirationTimeMs", 86400000L);

        var user = User.builder().id(1L).username("testuser").build();
        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );
        String token = shortExpiryProvider.generateToken(auth);

        // Wait for expiration
        Thread.sleep(10);

        boolean valid = shortExpiryProvider.validateToken(token);

        assertThat(valid).isFalse();
    }

    @Test
    void getUsernameFromToken_extractsUsername() {
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .build();
        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );
        String token = tokenProvider.generateToken(auth);

        String username = tokenProvider.getUsernameFromToken(token);

        assertThat(username).isEqualTo("testuser");
    }

    @Test
    void getUserIdFromToken_extractsUserId() {
        var user = User.builder()
                .id(42L)
                .username("testuser")
                .build();
        var auth = new UsernamePasswordAuthenticationToken(
                new UserImpl(user), null, Collections.emptyList()
        );
        String token = tokenProvider.generateToken(auth);

        Long userId = tokenProvider.getUserIdFromToken(token);

        assertThat(userId).isEqualTo(42L);
    }

    @Test
    void revokeRefreshToken_marksTokenAsRevoked() {
        String refreshToken = "test-refresh-token-123";

        assertThat(tokenProvider.isRefreshTokenRevoked(refreshToken)).isFalse();

        tokenProvider.revokeRefreshToken(refreshToken);

        assertThat(tokenProvider.isRefreshTokenRevoked(refreshToken)).isTrue();
    }

    @Test
    void revokeRefreshToken_allowsReCheck() {
        String refreshToken = "test-refresh-token-456";

        tokenProvider.revokeRefreshToken(refreshToken);
        assertThat(tokenProvider.isRefreshTokenRevoked(refreshToken)).isTrue();

        // Calling again should not throw
        tokenProvider.revokeRefreshToken(refreshToken);
        assertThat(tokenProvider.isRefreshTokenRevoked(refreshToken)).isTrue();
    }

    @Test
    void rotateRefreshToken_revokesOldAndCreatesNew() {
        String oldRefreshToken = "old-refresh-token";
        String username = "testuser";

        // First revoke the old token
        tokenProvider.revokeRefreshToken(oldRefreshToken);

        String newRefreshToken = tokenProvider.rotateRefreshToken(oldRefreshToken, username);

        assertThat(newRefreshToken).isNotNull();
        assertThat(newRefreshToken).isNotEqualTo(oldRefreshToken);
        assertThat(newRefreshToken.split("\\.")).hasSize(3);
    }

    @Test
    void revokeAllRefreshTokens_doesNotThrow() {
        var auth = mock(UsernamePasswordAuthenticationToken.class);

        // Should not throw
        tokenProvider.revokeAllRefreshTokens(auth);
    }

    @Test
    void generateToken_differentUsers_getDifferentTokens() {
        var user1 = User.builder().id(1L).username("user1").build();
        var user2 = User.builder().id(2L).username("user2").build();

        var auth1 = new UsernamePasswordAuthenticationToken(
                new UserImpl(user1), null, Collections.emptyList()
        );
        var auth2 = new UsernamePasswordAuthenticationToken(
                new UserImpl(user2), null, Collections.emptyList()
        );

        String token1 = tokenProvider.generateToken(auth1);
        String token2 = tokenProvider.generateToken(auth2);

        assertThat(token1).isNotEqualTo(token2);
    }

    @Test
    void getSigningKey_returnsValidKey() {
        // Use reflection to access private method
        Key key = getPrivateMethod(tokenProvider, "getSigningKey");

        assertThat(key).isNotNull();
        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
    }

    // Helper methods for reflection
    private void setPrivateField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field: " + fieldName, e);
        }
    }

    private Key getPrivateMethod(JwtTokenProvider provider, String methodName) {
        try {
            var method = provider.getClass().getDeclaredMethod(methodName);
            method.setAccessible(true);
            return (Key) method.invoke(provider);
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke method: " + methodName, e);
        }
    }
}
