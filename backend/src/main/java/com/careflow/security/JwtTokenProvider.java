package com.careflow.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.Key;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expirationMs}")
    private long expirationTimeMs;

    @Value("${jwt.refreshExpirationMs}")
    private long refreshExpirationTimeMs;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }

    private final ConcurrentHashMap<String, Long> revokedRefreshTokens = new ConcurrentHashMap<>();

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

    public boolean validateToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(authToken);
            return true;
        } catch (MalformedJwtException ex) {
            logger.error("Invalid JWT token");
        } catch (ExpiredJwtException ex) {
            logger.error("Expired JWT token");
            // Also mark expired tokens as revoked
            revokeRefreshToken(authToken);
        } catch (UnsupportedJwtException ex) {
            logger.error("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            logger.error("JWT claims string is empty.");
        }
        return false;
    }

    public boolean isRefreshTokenRevoked(String refreshToken) {
        return revokedRefreshTokens.containsKey(refreshToken);
    }

    public void revokeRefreshToken(String refreshToken) {
        revokedRefreshTokens.put(refreshToken, System.currentTimeMillis());
    }

    public void revokeAllRefreshTokens(java.security.Principal principal) {
        // In a full implementation, would iterate over user's active refresh tokens
        // and revoke them. For now, this is a placeholder.
    }

    public String rotateRefreshToken(String oldRefreshToken, String username) {
        // Revoke the old token
        revokeRefreshToken(oldRefreshToken);

        // Generate a new refresh token
        Authentication authentication = new UsernamePasswordAuthenticationToken(
            username, null, new java.util.ArrayList<>()
        );
        return generateRefreshToken(authentication);
    }
}