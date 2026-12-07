package com.careflow.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;

import java.security.Key;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import io.jsonwebtoken.SignatureAlgorithm;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expirationMs}")
    private long expirationTimeMs;

    @Value("${jwt.refreshExpirationMs}")
    private long refreshExpirationTimeMs;

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REVOKED_TOKEN_PREFIX = "revoked:token:";
    private static final String REVOKED_REFRESH_PREFIX = "revoked:refresh:";

    public JwtTokenProvider(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expirationMs}")
    private long expirationTimeMs;

    @Value("${jwt.refreshExpirationMs}")
    private long refreshExpirationTimeMs;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }

    public String generateToken(Authentication authentication) {
        UserImpl userDetails = (UserImpl) authentication.getPrincipal();
        Date expiryDate = new Date(System.currentTimeMillis() + expirationTimeMs);

        return Jwts.builder()
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date())
                .setExpiration(expiryDate)
                .claim("id", userDetails.getId())
                .claim("email", userDetails.getEmail())
                .claim("firstName", userDetails.getFirstName())
                .claim("lastName", userDetails.getLastName())
                .claim("roles", userDetails.getAuthorities().stream()
                        .map(object -> object.getAuthority())
                        .collect(Collectors.toList()))
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    public String generateRefreshToken(Authentication authentication) {
        UserImpl userDetails = (UserImpl) authentication.getPrincipal();
        Date expiryDate = new Date(System.currentTimeMillis() + refreshExpirationTimeMs);

        return Jwts.builder()
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date())
                .setExpiration(expiryDate)
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();

        return claims.get("id", Long.class);
    }

    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);
    private static final Logger auditLogger = LoggerFactory.getLogger("AUDIT");

    private void auditLog(String event, Map<String, Object> details) {
        details.put("timestamp", System.currentTimeMillis());
        details.put("event", event);
        auditLogger.info("AUDIT: {}", details);
    }

    public boolean validateToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(authToken);
            auditLog("TOKEN_VALIDATED", Map.of("result", "SUCCESS"));
            return true;
        } catch (MalformedJwtException ex) {
            auditLog("TOKEN_VALIDATION_FAILED", Map.of("reason", "MALFORMED", "error", ex.getMessage()));
            logger.error("Invalid JWT token");
        } catch (ExpiredJwtException ex) {
            auditLog("TOKEN_VALIDATION_FAILED", Map.of("reason", "EXPIRED", "error", ex.getMessage()));
            logger.error("Expired JWT token");
            // Also mark expired tokens as revoked
            revokeRefreshToken(authToken);
        } catch (UnsupportedJwtException ex) {
            auditLog("TOKEN_VALIDATION_FAILED", Map.of("reason", "UNSUPPORTED", "error", ex.getMessage()));
            logger.error("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            auditLog("TOKEN_VALIDATION_FAILED", Map.of("reason", "INVALID_ARGUMENT", "error", ex.getMessage()));
            logger.error("JWT claims string is empty.");
        }
        return false;
    }

    public boolean isRefreshTokenRevoked(String refreshToken) {
        String key = REVOKED_REFRESH_PREFIX + hashToken(refreshToken);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public boolean isAccessTokenRevoked(String accessToken) {
        String key = REVOKED_TOKEN_PREFIX + hashToken(accessToken);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public void revokeRefreshToken(String refreshToken) {
        String key = REVOKED_REFRESH_PREFIX + hashToken(refreshToken);
        long expiry = refreshExpirationTimeMs;
        redisTemplate.opsForValue().set(REVOKED_REFRESH_PREFIX + hashToken(refreshToken),
            System.currentTimeMillis(), Duration.ofMillis(refreshExpirationTimeMs));
        auditLog("TOKEN_REVOKED", Map.of("token", refreshToken.substring(0, Math.min(20, refreshToken.length())) + "..."));
    }

    public void revokeAccessToken(String accessToken) {
        String key = REVOKED_TOKEN_PREFIX + hashToken(accessToken);
        long expiry = expirationTimeMs;
        redisTemplate.opsForValue().set(REVOKED_TOKEN_PREFIX + hashToken(accessToken),
            System.currentTimeMillis(), Duration.ofMillis(expirationTimeMs));
        auditLog("TOKEN_REVOKED", Map.of("token", accessToken.substring(0, Math.min(20, accessToken.length())) + "..."));
    }

    public void revokeAllRefreshTokens(java.security.Principal principal) {
        // In a full implementation, would iterate over user's active refresh tokens
        // and revoke them. For now, this is a placeholder.
        auditLog("ALL_TOKENS_REVOKED", Map.of("principal", principal != null ? principal.getName() : "unknown"));
    }

    public String rotateRefreshToken(String oldRefreshToken, String username) {
        // Revoke the old token
        revokeRefreshToken(oldRefreshToken);

        // Generate a new refresh token
        Authentication authentication = new UsernamePasswordAuthenticationToken(
            username, null, new java.util.ArrayList<>()
        );
        String newToken = generateRefreshToken(authentication);
        auditLog("TOKEN_ROTATED", Map.of("username", username));
        return newToken;
    }

    private String hashToken(String token) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return String.valueOf(token.hashCode());
        }
    }
}